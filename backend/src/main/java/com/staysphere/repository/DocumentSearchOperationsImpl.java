package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import com.staysphere.entity.AuditLog;
import com.staysphere.entity.Bill;
import com.staysphere.entity.Booking;
import com.staysphere.entity.Guest;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.InventoryTransaction;
import com.staysphere.entity.PurchaseOrder;
import com.staysphere.entity.RoleEntity;
import com.staysphere.entity.Room;
import com.staysphere.entity.Staff;
import com.staysphere.entity.User;
import com.staysphere.entity.Vendor;
import com.staysphere.enums.AccountStatus;
import com.staysphere.enums.BookingStatus;
import com.staysphere.enums.PaymentStatus;
import com.staysphere.enums.Priority;
import com.staysphere.enums.PurchaseOrderStatus;
import com.staysphere.enums.RoomStatus;
import com.staysphere.enums.TaskStatus;
import com.staysphere.enums.VendorStatus;
import org.springframework.context.annotation.Profile;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@link DocumentSearchOperations} backed by {@code MongoTemplate}.
 *
 * <p>Searches that used to join tables ({@code guest.firstName}, {@code room.roomNumber})
 * resolve the matching ids first and then filter the owner document by
 * {@code $id}, because MongoDB has no cross-collection predicates inside a find.</p>
 */
@Component
@Profile("!demo")
@RequiredArgsConstructor
public class DocumentSearchOperationsImpl implements DocumentSearchOperations {

    private final MongoTemplate mongoTemplate;

    // ------------------------------------------------------------------ rooms

    @Override
    public Page<Room> searchRooms(String query, RoomStatus status, Long roomTypeId, Integer floor,
                                  Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(query)) {
            filters.add(Criteria.where("roomNumber").regex(contains(query)));
        }
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }
        if (roomTypeId != null) {
            filters.add(Criteria.where("roomType.$id").is(roomTypeId));
        }
        if (floor != null) {
            filters.add(Criteria.where("floorNumber").is(floor));
        }
        return page(Room.class, filters, pageable);
    }

    // --------------------------------------------------------------- bookings

    @Override
    public Page<Booking> searchBookings(BookingStatus status, Long guestId, Long roomId,
                                        LocalDate from, LocalDate to, String query,
                                        Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }
        if (guestId != null) {
            filters.add(Criteria.where("guest.$id").is(guestId));
        }
        if (roomId != null) {
            filters.add(Criteria.where("room.$id").is(roomId));
        }
        if (from != null) {
            filters.add(Criteria.where("checkOutDate").gte(from));
        }
        if (to != null) {
            filters.add(Criteria.where("checkInDate").lte(to));
        }
        if (hasText(query)) {
            Pattern pattern = contains(query);
            List<Long> guestIds = idsOf(Guest.class, new Criteria().orOperator(
                    Criteria.where("firstName").regex(pattern),
                    Criteria.where("lastName").regex(pattern),
                    Criteria.where("phone").regex(pattern)));
            List<Long> roomIdsInQuery = idsOf(Room.class,
                    Criteria.where("roomNumber").regex(pattern));
            List<Criteria> anyOf = new ArrayList<>();
            anyOf.add(Criteria.where("bookingRef").regex(pattern));
            if (!guestIds.isEmpty()) {
                anyOf.add(Criteria.where("guest.$id").in(guestIds));
            }
            if (!roomIdsInQuery.isEmpty()) {
                anyOf.add(Criteria.where("room.$id").in(roomIdsInQuery));
            }
            filters.add(new Criteria().orOperator(anyOf.toArray(new Criteria[0])));
        }
        return page(Booking.class, filters, pageable);
    }

    // ----------------------------------------------------------------- guests

    @Override
    public Page<Guest> searchGuests(String query, Boolean active, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(query)) {
            Pattern pattern = contains(query);
            filters.add(new Criteria().orOperator(
                    Criteria.where("firstName").regex(pattern),
                    Criteria.where("lastName").regex(pattern),
                    Criteria.where("email").regex(pattern),
                    Criteria.where("phone").regex(pattern),
                    Criteria.where("idProofNumber").regex(pattern)));
        }
        if (active != null) {
            filters.add(Criteria.where("active").is(active));
        }
        return page(Guest.class, filters, pageable);
    }

    // ------------------------------------------------------------------ bills

    @Override
    public Page<Bill> searchBills(PaymentStatus status, String query, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) {
            filters.add(Criteria.where("paymentStatus").is(status));
        }
        if (hasText(query)) {
            Pattern pattern = contains(query);
            List<Criteria> anyOf = new ArrayList<>();
            anyOf.add(Criteria.where("billNumber").regex(pattern));
            List<Long> guestIds = idsOf(Guest.class, Criteria.where("firstName").regex(pattern));
            List<Long> lastName = idsOf(Guest.class, Criteria.where("lastName").regex(pattern));
            lastName.stream().filter(id -> !guestIds.contains(id)).forEach(guestIds::add);
            if (!guestIds.isEmpty()) {
                anyOf.add(Criteria.where("guest.$id").in(guestIds));
            }
            List<Long> bookingIds = idsOf(Booking.class,
                    Criteria.where("bookingRef").regex(pattern));
            if (!bookingIds.isEmpty()) {
                anyOf.add(Criteria.where("booking.$id").in(bookingIds));
            }
            filters.add(new Criteria().orOperator(anyOf.toArray(new Criteria[0])));
        }
        return page(Bill.class, filters, pageable);
    }

    // -------------------------------------------------------------- amenities

    @Override
    public Page<Amenity> searchAmenities(String query, Boolean lowStock, Boolean active,
                                         Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(query)) {
            filters.add(Criteria.where("amenityName").regex(contains(query)));
        }
        if (active != null) {
            filters.add(Criteria.where("active").is(active));
        }
        if (!Boolean.TRUE.equals(lowStock)) {
            return page(Amenity.class, filters, pageable);
        }
        // Low stock compares two fields of the same document; the catalogue is
        // small, so the comparison runs in the application to keep the query
        // portable across MongoDB-compatible deployments.
        List<Amenity> low = mongoTemplate.find(query(filters), Amenity.class).stream()
                .filter(Amenity::isLowStock)
                .toList();
        return slice(low, pageable, low.size());
    }

    // ------------------------------------------------------------ tasks

    @Override
    public Page<HousekeepingTask> searchTasks(TaskStatus status, Priority priority, Long roomId,
                                              Long staffId, boolean mineOnly, Long myStaffId,
                                              Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }
        if (priority != null) {
            filters.add(Criteria.where("priority").is(priority));
        }
        if (roomId != null) {
            filters.add(Criteria.where("room.$id").is(roomId));
        }
        if (mineOnly && myStaffId == null) {
            // Asking for "my tasks" when the account has no staff record matches nothing.
            return Page.empty(pageable);
        }
        Long assignedTo = mineOnly ? myStaffId : staffId;
        if (assignedTo != null) {
            filters.add(Criteria.where("assignedStaff.$id").is(assignedTo));
        }
        return page(HousekeepingTask.class, filters, pageable);
    }

    @Override
    public List<HousekeepingTask> visibleTasks(Long staffId, boolean admin, Pageable pageable) {
        if (admin) {
            return mongoTemplate.find(query(List.of()).with(pageable), HousekeepingTask.class);
        }
        List<Criteria> anyOf = new ArrayList<>();
        if (staffId != null) {
            anyOf.add(Criteria.where("assignedStaff.$id").is(staffId));
        }
        anyOf.add(new Criteria().andOperator(
                Criteria.where("assignedStaff").is(null),
                Criteria.where("status").is(TaskStatus.PENDING)));
        Query query = Query.query(new Criteria().orOperator(anyOf.toArray(new Criteria[0])))
                .with(pageable);
        return mongoTemplate.find(query, HousekeepingTask.class);
    }

    // ---------------------------------------------------------- purchase orders

    @Override
    public Page<PurchaseOrder> searchPurchaseOrders(PurchaseOrderStatus status, Long vendorId,
                                                    String query, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }
        if (vendorId != null) {
            filters.add(Criteria.where("vendor.$id").is(vendorId));
        }
        if (hasText(query)) {
            Pattern pattern = contains(query);
            List<Criteria> anyOf = new ArrayList<>();
            anyOf.add(Criteria.where("poNumber").regex(pattern));
            List<Long> vendorIds = idsOf(Vendor.class,
                    Criteria.where("vendorName").regex(pattern));
            if (!vendorIds.isEmpty()) {
                anyOf.add(Criteria.where("vendor.$id").in(vendorIds));
            }
            filters.add(new Criteria().orOperator(anyOf.toArray(new Criteria[0])));
        }
        return page(PurchaseOrder.class, filters, pageable);
    }

    // ------------------------------------------------------------------ staff

    @Override
    public Page<Staff> searchStaff(String query, String department, Boolean active,
                                   Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(query)) {
            Pattern pattern = contains(query);
            filters.add(new Criteria().orOperator(
                    Criteria.where("firstName").regex(pattern),
                    Criteria.where("lastName").regex(pattern),
                    Criteria.where("staffCode").regex(pattern),
                    Criteria.where("designation").regex(pattern)));
        }
        if (hasText(department)) {
            filters.add(Criteria.where("department").regex(exact(department)));
        }
        if (active != null) {
            filters.add(Criteria.where("active").is(active));
        }
        return page(Staff.class, filters, pageable);
    }

    // ---------------------------------------------------------------- vendors

    @Override
    public Page<Vendor> searchVendors(String query, VendorStatus status, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(query)) {
            Pattern pattern = contains(query);
            filters.add(new Criteria().orOperator(
                    Criteria.where("vendorName").regex(pattern),
                    Criteria.where("contactPerson").regex(pattern),
                    Criteria.where("email").regex(pattern),
                    Criteria.where("phone").regex(pattern)));
        }
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }
        return page(Vendor.class, filters, pageable);
    }

    // ------------------------------------------------------------- audit logs

    @Override
    public Page<AuditLog> searchAuditLogs(String search, String action, LocalDate from,
                                         LocalDate to, Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(search)) {
            Pattern pattern = contains(search);
            filters.add(new Criteria().orOperator(
                    Criteria.where("username").regex(pattern),
                    Criteria.where("action").regex(pattern),
                    Criteria.where("entityType").regex(pattern),
                    Criteria.where("details").regex(pattern)));
        }
        if (hasText(action)) {
            filters.add(Criteria.where("action").is(action));
        }
        if (from != null) {
            filters.add(Criteria.where("createdAt").gte(from.atStartOfDay()));
        }
        if (to != null) {
            filters.add(Criteria.where("createdAt").lt(to.plusDays(1).atStartOfDay()));
        }
        return page(AuditLog.class, filters, pageable);
    }

    // ------------------------------------------------------------------ users

    @Override
    public Page<User> searchUsers(String search, AccountStatus status, String role,
                                  Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (hasText(search)) {
            Pattern pattern = contains(search);
            filters.add(new Criteria().orOperator(
                    Criteria.where("username").regex(pattern),
                    Criteria.where("fullName").regex(pattern),
                    Criteria.where("email").regex(pattern)));
        }
        if (status != null) {
            filters.add(Criteria.where("accountStatus").is(status));
        }
        if (hasText(role)) {
            // Roles are a @DBRef, so the role name is resolved to its id first.
            Long roleId = roleId(role.trim());
            if (roleId == null) {
                return Page.empty(pageable);
            }
            filters.add(Criteria.where("roles.$id").is(roleId));
        }
        return page(User.class, filters, pageable);
    }

    private Long roleId(String roleName) {
        Query query = Query.query(Criteria.where("roleName").is(roleName));
        query.fields().include("_id");
        return mongoTemplate.find(query, RoleEntity.class).stream()
                .map(RoleEntity::getId)
                .findFirst()
                .orElse(null);
    }

    // -------------------------------------------------- inventory transactions

    @Override
    public Page<InventoryTransaction> searchInventoryTransactions(Long amenityId,
                                                                 Pageable pageable) {
        List<Criteria> filters = new ArrayList<>();
        if (amenityId != null) {
            filters.add(Criteria.where("amenity.$id").is(amenityId));
        }
        return page(InventoryTransaction.class, filters, pageable);
    }

    // ---------------------------------------------------------------- helpers

    private <T> Page<T> page(Class<T> type, List<Criteria> filters, Pageable pageable) {
        Query query = query(filters).with(pageable);
        long total = mongoTemplate.count(Query.of(query).skip(-1).limit(-1), type);
        List<T> content = mongoTemplate.find(query, type);
        return new PageImpl<>(content, pageable, total);
    }

    private Page<Amenity> slice(List<Amenity> content, Pageable pageable, long total) {
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), content.size());
        List<Amenity> page = start >= content.size() ? List.of() : content.subList(start, end);
        return new PageImpl<>(page, pageable, total);
    }

    private static Query query(List<Criteria> filters) {
        if (filters.isEmpty()) {
            return new Query();
        }
        return Query.query(new Criteria().andOperator(filters.toArray(new Criteria[0])));
    }

    private <T> List<Long> idsOf(Class<T> type, Criteria criteria) {
        Query query = Query.query(criteria);
        query.fields().include("_id");
        return mongoTemplate.find(query, type).stream()
                .map(this::idOf)
                .filter(id -> id != null)
                .toList();
    }

    private Long idOf(Object document) {
        if (document instanceof com.staysphere.entity.PersistableDocument persistable) {
            return persistable.getId();
        }
        return null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static Pattern contains(String value) {
        return Pattern.compile(".*" + Pattern.quote(value.trim()) + ".*", Pattern.CASE_INSENSITIVE);
    }

    private static Pattern exact(String value) {
        return Pattern.compile("^" + Pattern.quote(value.trim()) + "$", Pattern.CASE_INSENSITIVE);
    }
}
