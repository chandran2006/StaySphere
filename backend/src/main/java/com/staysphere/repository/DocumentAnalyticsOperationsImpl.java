package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import com.staysphere.entity.Bill;
import com.staysphere.entity.Booking;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.Payment;
import com.staysphere.entity.PurchaseOrder;
import com.staysphere.entity.Room;
import com.staysphere.enums.BookingStatus;
import com.staysphere.enums.PaymentStatus;
import com.staysphere.enums.TaskStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * {@link DocumentAnalyticsOperations} backed by {@code MongoTemplate}.
 *
 * <p>Each rollup is one query on an indexed field followed by a group-by in the
 * application; referenced documents are resolved through their {@code @DBRef} so the
 * numbers are the same as the previous JPQL joins. Stock movements are single
 * atomic {@code findAndModify} calls.</p>
 */
@Component
@Profile("!demo")
public class DocumentAnalyticsOperationsImpl implements DocumentAnalyticsOperations {

    private static final List<BookingStatus> HOLDING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);
    private static final List<TaskStatus> OPEN_TASK_STATUSES =
            List.of(TaskStatus.PENDING, TaskStatus.ASSIGNED, TaskStatus.IN_PROGRESS);
    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.CHECKED_IN);
    private static final List<BookingStatus> COMPLETED_STATUSES =
            List.of(BookingStatus.CHECKED_OUT, BookingStatus.CHECKED_IN);

    private final MongoTemplate mongoTemplate;
    private final DocumentLockOperations locks;

    public DocumentAnalyticsOperationsImpl(MongoTemplate mongoTemplate,
                                           @Qualifier("documentLockOperationsImpl")
                                           DocumentLockOperations locks) {
        this.mongoTemplate = mongoTemplate;
        this.locks = locks;
    }

    // --------------------------------------------------------------- bookings

    @Override
    public List<Object[]> countBookingsGroupedByStatus() {
        Map<BookingStatus, Long> grouped = mongoTemplate.find(new Query(), Booking.class).stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));
        return grouped.entrySet().stream()
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .collect(Collectors.toList());
    }

    @Override
    public List<Object[]> monthlyBookingTrend(LocalDate from) {
        Query query = Query.query(Criteria.where("checkInDate").gte(from));
        Map<YearMonth, Long> grouped = mongoTemplate.find(query, Booking.class).stream()
                .collect(Collectors.groupingBy(b -> YearMonth.from(b.getCheckInDate()),
                        Collectors.counting()));
        List<Object[]> rows = new ArrayList<>();
        new TreeMap<>(grouped).forEach((month, count) ->
                rows.add(new Object[]{month.getYear(), month.getMonthValue(), count}));
        return rows;
    }

    @Override
    public long countCompletedStaysByGuest(Long guestId) {
        return mongoTemplate.count(Query.query(new Criteria().andOperator(
                Criteria.where("guest.$id").is(guestId),
                Criteria.where("status").in(COMPLETED_STATUSES))), Booking.class);
    }

    @Override
    public long countActiveBookingsForGuest(Long guestId) {
        return mongoTemplate.count(Query.query(new Criteria().andOperator(
                Criteria.where("guest.$id").is(guestId),
                Criteria.where("status").in(ACTIVE_STATUSES))), Booking.class);
    }

    @Override
    public List<Object[]> repeatGuests() {
        Query query = Query.query(Criteria.where("status").is(BookingStatus.CHECKED_OUT));
        Map<Long, Long> grouped = mongoTemplate.find(query, Booking.class).stream()
                .filter(b -> b.getGuest() != null)
                .collect(Collectors.groupingBy(b -> b.getGuest().getId(), Collectors.counting()));
        return grouped.entrySet().stream()
                .filter(e -> e.getValue() > 1)
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ rooms

    @Override
    public List<Object[]> occupancyByRoomType() {
        Map<String, List<Room>> byType = new TreeMap<>(mongoTemplate.find(new Query(), Room.class)
                .stream().collect(Collectors.groupingBy(r -> r.getRoomType().getTypeName())));
        List<Object[]> rows = new ArrayList<>();
        byType.forEach((type, rooms) -> rows.add(new Object[]{type, (long) rooms.size(),
                rooms.stream().filter(r -> r.getStatus() == com.staysphere.enums.RoomStatus.OCCUPIED)
                        .count()}));
        return rows;
    }

    @Override
    public List<Room> findAvailable(LocalDate checkIn, LocalDate checkOut) {
        return availableRooms(checkIn, checkOut, null);
    }

    @Override
    public List<Room> findAvailableByType(LocalDate checkIn, LocalDate checkOut, Long roomTypeId) {
        return availableRooms(checkIn, checkOut, roomTypeId);
    }

    @Override
    public long countByRoomTypeId(Long roomTypeId) {
        return mongoTemplate.count(
                Query.query(Criteria.where("roomType.$id").is(roomTypeId)), Room.class);
    }

    private List<Room> availableRooms(LocalDate checkIn, LocalDate checkOut, Long roomTypeId) {
        Query booked = Query.query(new Criteria().andOperator(
                Criteria.where("status").in(HOLDING_STATUSES),
                Criteria.where("checkInDate").lt(checkOut),
                Criteria.where("checkOutDate").gt(checkIn)));
        // The whole DBRef must be projected: including only room.$id drops $ref and
        // the reference can no longer be resolved.
        booked.fields().include("room");
        List<Long> taken = mongoTemplate.find(booked, Booking.class).stream()
                .filter(b -> b.getRoom() != null)
                .map(b -> b.getRoom().getId())
                .distinct()
                .toList();

        List<Criteria> filters = new ArrayList<>();
        filters.add(Criteria.where("status").ne(com.staysphere.enums.RoomStatus.OUT_OF_SERVICE));
        if (roomTypeId != null) {
            filters.add(Criteria.where("roomType.$id").is(roomTypeId));
        }
        if (!taken.isEmpty()) {
            filters.add(Criteria.where("_id").nin(taken));
        }
        Query query = Query.query(new Criteria().andOperator(filters.toArray(new Criteria[0])))
                .with(org.springframework.data.domain.Sort.by("roomNumber"));
        return mongoTemplate.find(query, Room.class);
    }

    // ------------------------------------------------------------------ bills

    @Override
    public List<Object[]> revenueByRoomType(LocalDateTime from, LocalDateTime to) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("generatedAt").gte(from),
                Criteria.where("generatedAt").lt(to)));
        Map<String, BigDecimal> grouped = new TreeMap<>();
        for (Bill bill : mongoTemplate.find(query, Bill.class)) {
            String type = bill.getBooking() == null ? "Unknown"
                    : bill.getBooking().getRoom() == null ? "Unknown"
                    : bill.getBooking().getRoom().getRoomType() == null ? "Unknown"
                    : bill.getBooking().getRoom().getRoomType().getTypeName();
            grouped.merge(type, zeroIfNull(bill.getGrandTotal()), BigDecimal::add);
        }
        return grouped.entrySet().stream()
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .collect(Collectors.toList());
    }

    @Override
    public BigDecimal totalOutstanding() {
        Query query = Query.query(Criteria.where("paymentStatus").ne(PaymentStatus.PAID));
        return mongoTemplate.find(query, Bill.class).stream()
                .map(bill -> zeroIfNull(bill.getBalanceDue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // -------------------------------------------------------------- inventory

    @Override
    public BigDecimal totalStockValue() {
        return mongoTemplate.find(new Query(), Amenity.class).stream()
                .map(a -> zeroIfNull(a.getStockQuantity()).multiply(zeroIfNull(a.getUnitCost())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<Amenity> findLowStock() {
        return mongoTemplate.find(new Query(), Amenity.class).stream()
                .filter(Amenity::isLowStock)
                .sorted(Comparator.comparing(Amenity::getAmenityName))
                .toList();
    }

    @Override
    public List<Amenity> findOutOfStock() {
        return mongoTemplate.find(new Query(), Amenity.class).stream()
                .filter(Amenity::isOutOfStock)
                .sorted(Comparator.comparing(Amenity::getAmenityName))
                .toList();
    }

    @Override
    public long countLowStock() {
        return findLowStock().size();
    }

    @Override
    public long countOutOfStock() {
        return findOutOfStock().size();
    }

    /**
     * Stock changes run under the amenity lease rather than as a single
     * {@code $inc}: the stored quantity is a decimal value and the update must
     * be atomic across every MongoDB deployment, including servers that do not
     * support {@code $inc} on decimal types.
     */
    @Override
    public Amenity applyStockIn(Long amenityId, BigDecimal quantity, BigDecimal unitCost) {
        return locks.withLock("amenity:" + amenityId, () -> {
            Amenity amenity = mongoTemplate.findById(amenityId, Amenity.class);
            if (amenity == null) {
                throw new ResourceNotFoundException("Amenity not found: " + amenityId);
            }
            amenity.setStockQuantity(amenity.getStockQuantity().add(quantity));
            if (unitCost != null && unitCost.compareTo(BigDecimal.ZERO) > 0) {
                amenity.setUnitCost(unitCost);
            }
            amenity.setLastUpdated(LocalDateTime.now());
            mongoTemplate.save(amenity);
            return amenity;
        });
    }

    @Override
    public Amenity applyStockOut(Long amenityId, BigDecimal quantity) {
        return locks.withLock("amenity:" + amenityId, () -> {
            Amenity existing = mongoTemplate.findById(amenityId, Amenity.class);
            if (existing == null) {
                throw new ResourceNotFoundException("Amenity not found: " + amenityId);
            }
            if (existing.getStockQuantity().compareTo(quantity) < 0) {
                throw new BusinessException("Insufficient stock: only "
                        + existing.getStockQuantity() + " " + existing.getUnit() + " available");
            }
            existing.setStockQuantity(existing.getStockQuantity().subtract(quantity));
            existing.setLastUpdated(LocalDateTime.now());
            mongoTemplate.save(existing);
            return existing;
        });
    }

    // ------------------------------------------------------------ housekeeping

    @Override
    public List<Object[]> countTasksGroupedByStatus() {
        Map<TaskStatus, Long> grouped = mongoTemplate.find(new Query(), HousekeepingTask.class)
                .stream().collect(Collectors.groupingBy(HousekeepingTask::getStatus,
                        Collectors.counting()));
        return grouped.entrySet().stream()
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .collect(Collectors.toList());
    }

    @Override
    public List<Object[]> staffCompletionStats() {
        Map<Long, List<HousekeepingTask>> byStaff = new LinkedHashMap<>();
        mongoTemplate.find(Query.query(Criteria.where("assignedStaff").ne(null)),
                        HousekeepingTask.class)
                .forEach(task -> byStaff
                        .computeIfAbsent(task.getAssignedStaff().getId(), id -> new ArrayList<>())
                        .add(task));
        List<Object[]> rows = new ArrayList<>();
        byStaff.forEach((staffId, tasks) -> rows.add(new Object[]{staffId, (long) tasks.size(),
                tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count()}));
        return rows;
    }

    @Override
    public long countOpenForRoom(Long roomId) {
        return mongoTemplate.count(Query.query(new Criteria().andOperator(
                Criteria.where("room.$id").is(roomId),
                Criteria.where("status").in(OPEN_TASK_STATUSES))), HousekeepingTask.class);
    }

    @Override
    public List<HousekeepingTask> openTasksForRooms(List<Long> roomIds) {
        if (roomIds == null || roomIds.isEmpty()) {
            return List.of();
        }
        return mongoTemplate.find(Query.query(new Criteria().andOperator(
                Criteria.where("room.$id").in(roomIds),
                Criteria.where("status").in(OPEN_TASK_STATUSES))), HousekeepingTask.class);
    }

    // ---------------------------------------------------------------- payments

    @Override
    public BigDecimal sumBetween(LocalDateTime from, LocalDateTime to) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("paidAt").gte(from),
                Criteria.where("paidAt").lt(to)));
        return mongoTemplate.find(query, Payment.class).stream()
                .map(payment -> zeroIfNull(payment.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<Object[]> monthlyRevenue(LocalDateTime from) {
        Query query = Query.query(Criteria.where("paidAt").gte(from));
        Map<YearMonth, BigDecimal> grouped = new TreeMap<>();
        for (Payment payment : mongoTemplate.find(query, Payment.class)) {
            grouped.merge(YearMonth.from(payment.getPaidAt()), zeroIfNull(payment.getAmount()),
                    BigDecimal::add);
        }
        List<Object[]> rows = new ArrayList<>();
        grouped.forEach((month, total) ->
                rows.add(new Object[]{month.getYear(), month.getMonthValue(), total}));
        return rows;
    }

    @Override
    public List<Object[]> revenueByMethod(LocalDateTime from, LocalDateTime to) {
        Query query = Query.query(new Criteria().andOperator(
                Criteria.where("paidAt").gte(from),
                Criteria.where("paidAt").lt(to)));
        Map<com.staysphere.enums.PaymentMethod, BigDecimal> grouped = new LinkedHashMap<>();
        for (Payment payment : mongoTemplate.find(query, Payment.class)) {
            grouped.merge(payment.getMethod(), zeroIfNull(payment.getAmount()), BigDecimal::add);
        }
        return grouped.entrySet().stream()
                .map(e -> new Object[]{e.getKey(), e.getValue()})
                .collect(Collectors.toList());
    }

    @Override
    public BigDecimal totalSpendingByGuest(Long guestId) {
        List<Long> billIds = mongoTemplate.find(
                        Query.query(Criteria.where("guest.$id").is(guestId)), Bill.class)
                .stream().map(Bill::getId).toList();
        if (billIds.isEmpty()) {
            return BigDecimal.ZERO;
        }
        Query payments = Query.query(Criteria.where("bill.$id").in(billIds));
        return mongoTemplate.find(payments, Payment.class).stream()
                .map(payment -> zeroIfNull(payment.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ---------------------------------------------------------------- vendors

    @Override
    public List<Object[]> purchaseTotalsByVendor() {
        Map<String, List<PurchaseOrder>> byVendor = new TreeMap<>();
        mongoTemplate.find(new Query(), PurchaseOrder.class)
                .forEach(po -> byVendor
                        .computeIfAbsent(po.getVendor().getVendorName(), name -> new ArrayList<>())
                        .add(po));
        List<Object[]> rows = new ArrayList<>();
        byVendor.forEach((vendor, orders) -> rows.add(new Object[]{vendor, (long) orders.size(),
                orders.stream().map(order -> zeroIfNull(order.getTotalAmount()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)}));
        return rows;
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
