package com.staysphere.service;

import com.staysphere.dto.BillingDtos;
import com.staysphere.dto.ReportDtos;
import com.staysphere.entity.*;
import com.staysphere.enums.PaymentMethod;
import com.staysphere.enums.RoomStatus;
import com.staysphere.enums.TaskStatus;
import com.staysphere.mapper.BookingMapper;
import com.staysphere.mapper.InventoryMapper;
import com.staysphere.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class ReportService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final AmenityRepository amenityRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final HousekeepingTaskRepository taskRepository;
    private final StaffRepository staffRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final VendorRepository vendorRepository;
    private final CheckInRepository checkInRepository;

    @Transactional(readOnly = true)
    public ReportDtos.OccupancyReport occupancy(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end = to == null ? start : to;
        List<Room> rooms = roomRepository.findAll();

        Map<String, List<Room>> byType = rooms.stream()
                .collect(Collectors.groupingBy(r -> r.getRoomType().getTypeName(), TreeMap::new, Collectors.toList()));

        List<ReportDtos.OccupancyRow> rows = new ArrayList<>();
        for (Map.Entry<String, List<Room>> entry : byType.entrySet()) {
            List<Room> list = entry.getValue();
            long occupied = count(list, RoomStatus.OCCUPIED);
            long available = count(list, RoomStatus.AVAILABLE);
            long reserved = count(list, RoomStatus.RESERVED);
            long cleaning = count(list, RoomStatus.CLEANING);
            long maintenance = count(list, RoomStatus.MAINTENANCE)
                    + count(list, RoomStatus.OUT_OF_SERVICE);
            BigDecimal pct = list.isEmpty() ? BigDecimal.ZERO
                    : BigDecimal.valueOf(occupied * 100.0 / list.size()).setScale(1, RoundingMode.HALF_UP);
            rows.add(new ReportDtos.OccupancyRow(entry.getKey(), list.size(), available, occupied,
                    reserved, cleaning, maintenance, pct));
        }

        long totalRooms = rooms.size();
        long occupied = count(rooms, RoomStatus.OCCUPIED);
        long available = count(rooms, RoomStatus.AVAILABLE);
        BigDecimal pct = totalRooms == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(occupied * 100.0 / totalRooms).setScale(1, RoundingMode.HALF_UP);

        return new ReportDtos.OccupancyReport(start, end, LocalDateTime.now(),
                totalRooms, occupied, available, pct, rows);
    }

    private long count(List<Room> rooms, RoomStatus status) {
        return rooms.stream().filter(r -> r.getStatus() == status).count();
    }

    @Transactional(readOnly = true)
    public ReportDtos.RevenueReport revenue(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        LocalDateTime startTs = start.atStartOfDay();
        LocalDateTime endTs = end.plusDays(1).atStartOfDay();

        List<Payment> payments = paymentRepository.findByPaidAtBetweenOrderByPaidAtAsc(startTs, endTs);
        List<Bill> bills = billRepository.findByGeneratedAtBetweenOrderByGeneratedAtAsc(startTs, endTs);

        Map<LocalDate, BigDecimal> collectedByDay = payments.stream()
                .collect(Collectors.groupingBy(p -> p.getPaidAt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, Payment::getAmount, BigDecimal::add)));
        Map<LocalDate, BigDecimal> billedByDay = bills.stream()
                .collect(Collectors.groupingBy(b -> b.getGeneratedAt().toLocalDate(),
                        Collectors.reducing(BigDecimal.ZERO, Bill::getGrandTotal, BigDecimal::add)));

        List<ReportDtos.RevenuePoint> daily = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            daily.add(new ReportDtos.RevenuePoint(d,
                    collectedByDay.getOrDefault(d, BigDecimal.ZERO),
                    billedByDay.getOrDefault(d, BigDecimal.ZERO)));
        }

        BigDecimal totalCollected = payments.stream().map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalBilled = bills.stream().map(Bill::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxCollected = bills.stream().map(Bill::getTaxAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = bills.stream().map(Bill::getBalanceDue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ReportDtos.NamedAmount> byRoomType = billRepository
                .revenueByRoomType(startTs, endTs).stream()
                .map(row -> new ReportDtos.NamedAmount((String) row[0], (BigDecimal) row[1]))
                .toList();

        List<ReportDtos.NamedAmount> byMethod = paymentRepository
                .revenueByMethod(startTs, endTs).stream()
                .map(row -> new ReportDtos.NamedAmount(((PaymentMethod) row[0]).name(), (BigDecimal) row[1]))
                .toList();

        return new ReportDtos.RevenueReport(start, end, LocalDateTime.now(), totalCollected,
                totalBilled, taxCollected, outstanding, daily, byRoomType, byMethod);
    }

    @Transactional(readOnly = true)
    public ReportDtos.BookingReport bookings(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;

        List<Booking> bookings = bookingRepository.findForPeriod(start, end);
        long cancelled = bookings.stream().filter(b ->
                b.getStatus() == com.staysphere.enums.BookingStatus.CANCELLED).count();
        long completed = bookings.stream().filter(b ->
                b.getStatus() == com.staysphere.enums.BookingStatus.CHECKED_OUT).count();
        long checkedIn = bookings.stream().filter(b ->
                b.getStatus() == com.staysphere.enums.BookingStatus.CHECKED_IN).count();
        BigDecimal totalValue = bookings.stream().filter(b ->
                        b.getStatus() != com.staysphere.enums.BookingStatus.CANCELLED)
                .map(Booking::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<com.staysphere.enums.BookingStatus, Long> grouped = bookings.stream()
                .collect(Collectors.groupingBy(Booking::getStatus, Collectors.counting()));
        List<ReportDtos.NamedAmount> distribution = grouped.entrySet().stream()
                .map(e -> new ReportDtos.NamedAmount(e.getKey().name(), BigDecimal.valueOf(e.getValue())))
                .sorted(Comparator.comparing(ReportDtos.NamedAmount::label))
                .toList();

        List<com.staysphere.dto.BookingDtos.BookingResponse> rows = bookings.stream()
                .map(b -> BookingMapper.toResponse(b,
                        checkInRepository.existsByBookingId(b.getId()),
                        billRepository.existsByBookingId(b.getId())))
                .toList();

        return new ReportDtos.BookingReport(start, end, LocalDateTime.now(),
                bookings.size(), cancelled, completed, checkedIn, totalValue, rows, distribution);
    }

    @Transactional(readOnly = true)
    public ReportDtos.InventoryReport inventory() {
        List<Amenity> amenities = amenityRepository.findAll(
                org.springframework.data.domain.Sort.by("amenityName"));
        List<com.staysphere.dto.InventoryDtos.InventoryTxnResponse> recent =
                transactionRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(50)
                        .map(InventoryMapper::toResponse).toList();

        return new ReportDtos.InventoryReport(
                LocalDateTime.now(),
                amenityRepository.totalStockValue(),
                amenities.size(),
                amenityRepository.countLowStock(),
                amenityRepository.countOutOfStock(),
                amenities.stream().map(InventoryMapper::toResponse).toList(),
                recent);
    }

    @Transactional(readOnly = true)
    public ReportDtos.HousekeepingReport housekeeping(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        List<HousekeepingTask> tasks = taskRepository
                .findByAssignedDateBetweenOrderByAssignedDateAsc(start, end);

        Map<TaskStatus, Long> grouped = tasks.stream()
                .collect(Collectors.groupingBy(HousekeepingTask::getStatus, Collectors.counting()));
        List<ReportDtos.NamedAmount> distribution = Arrays.stream(TaskStatus.values())
                .map(s -> new ReportDtos.NamedAmount(s.name(),
                        BigDecimal.valueOf(grouped.getOrDefault(s, 0L))))
                .toList();

        Map<Long, Staff> staffById = staffRepository.findAll().stream()
                .collect(Collectors.toMap(Staff::getId, Function.identity()));
        List<ReportDtos.StaffStat> staffStats = taskRepository.staffCompletionStats().stream()
                .map(row -> {
                    Long staffId = ((Number) row[0]).longValue();
                    long total = ((Number) row[1]).longValue();
                    long completed = row[2] == null ? 0 : ((Number) row[2]).longValue();
                    BigDecimal rate = total == 0 ? BigDecimal.ZERO
                            : BigDecimal.valueOf(completed * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
                    Staff staff = staffById.get(staffId);
                    return new ReportDtos.StaffStat(staffId,
                            staff == null ? "Staff #" + staffId : staff.getFullName(),
                            total, completed, rate);
                })
                .sorted(Comparator.comparing(ReportDtos.StaffStat::staffName))
                .toList();

        long completed = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long open = tasks.stream().filter(t -> t.getStatus().isOpen()).count();

        return new ReportDtos.HousekeepingReport(start, end, LocalDateTime.now(),
                tasks.size(), completed, open, distribution, staffStats);
    }

    @Transactional(readOnly = true)
    public ReportDtos.VendorReport vendors() {
        List<PurchaseOrder> orders = purchaseOrderRepository.findAll();
        Map<String, List<PurchaseOrder>> byVendor = orders.stream()
                .collect(Collectors.groupingBy(o -> o.getVendor().getVendorName(), TreeMap::new, Collectors.toList()));

        // Include vendors with no orders so the report is complete.
        for (Vendor v : vendorRepository.findAll()) {
            byVendor.computeIfAbsent(v.getVendorName(), k -> new ArrayList<>());
        }

        List<ReportDtos.VendorSpendRow> rows = byVendor.entrySet().stream()
                .map(e -> {
                    BigDecimal total = e.getValue().stream().map(PurchaseOrder::getTotalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal received = e.getValue().stream()
                            .filter(o -> o.getStatus() == com.staysphere.enums.PurchaseOrderStatus.RECEIVED)
                            .map(PurchaseOrder::getTotalAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new ReportDtos.VendorSpendRow(e.getKey(), e.getValue().size(), total, received);
                })
                .toList();

        BigDecimal grandTotal = rows.stream().map(ReportDtos.VendorSpendRow::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReportDtos.VendorReport(LocalDateTime.now(), grandTotal, rows);
    }

    @Transactional(readOnly = true)
    public List<BillingDtos.BillResponse> guestInvoices(Long guestId) {
        return billRepository.findAll((root, cq, cb) ->
                        cb.equal(root.get("guest").get("id"), guestId))
                .stream().map(com.staysphere.mapper.BillingMapper::toResponse).toList();
    }
}
