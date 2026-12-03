package com.staysphere.service;

import com.staysphere.dto.*;
import com.staysphere.entity.*;
import com.staysphere.enums.*;
import com.staysphere.mapper.*;
import com.staysphere.repository.*;
import com.staysphere.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class DashboardService {

    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM yy");

    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final BookingRepository bookingRepository;
    private final CheckInRepository checkInRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final HousekeepingTaskRepository taskRepository;
    private final AmenityRepository amenityRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final MaintenanceRequestRepository maintenanceRepository;
    private final StaffRepository staffRepository;
    private final RoomService roomService;
    private final CurrentUser currentUser;

    protected DashboardService(RoomRepository rr, GuestRepository gr, BookingRepository br,
                               CheckInRepository cir, BillRepository bilr, PaymentRepository pr,
                               HousekeepingTaskRepository tr, AmenityRepository ar,
                               PurchaseOrderRepository por, InventoryTransactionRepository itr,
                               MaintenanceRequestRepository mr, StaffRepository sr,
                               RoomService rs, CurrentUser cu) {
        this.roomRepository = rr; this.guestRepository = gr; this.bookingRepository = br;
        this.checkInRepository = cir; this.billRepository = bilr; this.paymentRepository = pr;
        this.taskRepository = tr; this.amenityRepository = ar; this.purchaseOrderRepository = por;
        this.transactionRepository = itr; this.maintenanceRepository = mr; this.staffRepository = sr;
        this.roomService = rs; this.currentUser = cu;
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public DashboardDtos.AdminDashboard admin() {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();
        YearMonth thisMonth = YearMonth.from(today);
        LocalDateTime monthStart = thisMonth.atDay(1).atStartOfDay();

        long pendingHousekeeping = taskRepository.countByStatus(TaskStatus.PENDING)
                + taskRepository.countByStatus(TaskStatus.ASSIGNED)
                + taskRepository.countByStatus(TaskStatus.IN_PROGRESS);
        long pendingPos = purchaseOrderRepository.countByStatus(PurchaseOrderStatus.PENDING_APPROVAL)
                + purchaseOrderRepository.countByStatus(PurchaseOrderStatus.APPROVED)
                + purchaseOrderRepository.countByStatus(PurchaseOrderStatus.ORDERED);

        Map<String, Long> housekeepingOverview = new LinkedHashMap<>();
        for (TaskStatus status : TaskStatus.values()) {
            housekeepingOverview.put(status.name(), taskRepository.countByStatus(status));
        }

        return new DashboardDtos.AdminDashboard(
                roomRepository.count(),
                roomRepository.countByStatus(RoomStatus.AVAILABLE),
                roomRepository.countByStatus(RoomStatus.OCCUPIED),
                roomRepository.countByStatus(RoomStatus.RESERVED),
                roomRepository.countByStatus(RoomStatus.MAINTENANCE),
                roomRepository.countByStatus(RoomStatus.CLEANING),
                bookingRepository.countByCheckInDateAndStatus(today, BookingStatus.CONFIRMED),
                bookingRepository.countByCheckOutDateAndStatus(today, BookingStatus.CHECKED_IN),
                guestRepository.countByActiveTrue(),
                paymentRepository.sumBetween(dayStart, dayEnd),
                paymentRepository.sumBetween(monthStart, dayEnd),
                billRepository.totalOutstanding(),
                pendingHousekeeping,
                amenityRepository.countLowStock(),
                pendingPos,
                monthlyRevenueTrend(),
                occupancyByRoomType(),
                bookingTrend(),
                revenueByRoomType(),
                bookingStatusDistribution(),
                bookingRepository.findTop8ByOrderByCreatedAtDesc().stream()
                        .map(this::bookingResponse).toList(),
                bookingRepository.findByCheckInDateAndStatusOrderByBookingRef(today, BookingStatus.CONFIRMED)
                        .stream().map(this::bookingResponse).toList(),
                bookingRepository.findByCheckOutDateAndStatusOrderByBookingRef(today, BookingStatus.CHECKED_IN)
                        .stream().map(this::bookingResponse).toList(),
                paymentRepository.findTop8ByOrderByPaidAtDesc().stream()
                        .map(BillingMapper::toResponse).toList(),
                amenityRepository.findLowStock().stream().limit(6)
                        .map(InventoryMapper::toResponse).toList(),
                purchaseOrderRepository.findByStatusInOrderByOrderDateDesc(List.of(
                                PurchaseOrderStatus.PENDING_APPROVAL,
                                PurchaseOrderStatus.APPROVED,
                                PurchaseOrderStatus.ORDERED))
                        .stream().limit(6).map(PurchaseMapper::toResponse).toList(),
                housekeepingOverview);
    }

    // -------------------------------------------------------------- reception

    @Transactional(readOnly = true)
    public DashboardDtos.ReceptionDashboard reception() {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();

        Map<String, Long> roomStatus = new LinkedHashMap<>();
        for (RoomStatus status : RoomStatus.values()) {
            roomStatus.put(status.name(), roomRepository.countByStatus(status));
        }

        List<BookingDtos.BookingResponse> arrivals = bookingRepository
                .findByCheckInDateAndStatusOrderByBookingRef(today, BookingStatus.CONFIRMED)
                .stream().map(this::bookingResponse).toList();
        List<BookingDtos.BookingResponse> departures = bookingRepository
                .findByCheckOutDateAndStatusOrderByBookingRef(today, BookingStatus.CHECKED_IN)
                .stream().map(this::bookingResponse).toList();

        return new DashboardDtos.ReceptionDashboard(
                arrivals.size(),
                departures.size(),
                roomRepository.countByStatus(RoomStatus.AVAILABLE),
                roomRepository.countByStatus(RoomStatus.OCCUPIED),
                bookingRepository.countByStatus(BookingStatus.CONFIRMED)
                        + bookingRepository.countByStatus(BookingStatus.PENDING),
                paymentRepository.sumBetween(dayStart, dayEnd),
                arrivals,
                departures,
                bookingRepository.findTop10ByStatusAndCheckInDateAfterOrderByCheckInDateAsc(
                                BookingStatus.CONFIRMED, today)
                        .stream().map(this::bookingResponse).toList(),
                roomStatus,
                checkInRepository.countByStatus(CheckInStatus.CHECKED_IN),
                billRepository.countByPaymentStatus(PaymentStatus.PENDING)
                        + billRepository.countByPaymentStatus(PaymentStatus.PARTIALLY_PAID));
    }

    // ----------------------------------------------------------- housekeeping

    @Transactional(readOnly = true)
    public DashboardDtos.HousekeepingDashboard housekeeping() {
        long total = taskRepository.count();
        List<HousekeepingDtos.TaskResponse> tasks = visibleTasks();
        List<HousekeepingDtos.MaintenanceResponse> maintenance = maintenanceRepository
                .findByStatusInOrderByReportedAtDesc(
                        List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS))
                .stream().limit(10).map(HousekeepingMapper::toResponse).toList();

        return new DashboardDtos.HousekeepingDashboard(
                total,
                taskRepository.countByStatus(TaskStatus.PENDING),
                taskRepository.countByStatus(TaskStatus.IN_PROGRESS),
                taskRepository.countByStatus(TaskStatus.COMPLETED),
                taskRepository.countByStatus(TaskStatus.ASSIGNED),
                roomRepository.countByStatus(RoomStatus.CLEANING),
                maintenanceRepository.countByStatusIn(
                        List.of(MaintenanceStatus.OPEN, MaintenanceStatus.IN_PROGRESS)),
                tasks,
                maintenance,
                roomService.summary());
    }

    /** Admins see every task; housekeeping staff see their own plus unassigned pending work. */
    private List<HousekeepingDtos.TaskResponse> visibleTasks() {
        boolean isAdmin = currentUser.username().equals("anonymous")
                || currentUser.entity().hasRole(Role.ADMIN);
        if (isAdmin) {
            return taskRepository.findAll(PageRequest.of(0, 20,
                            Sort.by(Sort.Direction.DESC, "createdAt")))
                    .getContent().stream().map(HousekeepingMapper::toResponse).toList();
        }
        Long staffId = staffRepository.findByUserId(currentUser.idOrNull())
                .map(Staff::getId).orElse(null);
        return taskRepository.findAll((root, cq, cb) -> {
            var mine = staffId == null
                    ? cb.disjunction()
                    : cb.equal(root.get("assignedStaff").get("id"), staffId);
            var unassigned = cb.and(
                    cb.isNull(root.get("assignedStaff")),
                    cb.equal(root.get("status"), TaskStatus.PENDING));
            return cb.or(mine, unassigned);
        }, PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "priority"))).getContent().stream()
                .map(HousekeepingMapper::toResponse).toList();
    }

    // --------------------------------------------------------------- purchase

    @Transactional(readOnly = true)
    public DashboardDtos.PurchaseDashboard purchase() {
        long pendingPos = purchaseOrderRepository.countByStatus(PurchaseOrderStatus.PENDING_APPROVAL)
                + purchaseOrderRepository.countByStatus(PurchaseOrderStatus.APPROVED)
                + purchaseOrderRepository.countByStatus(PurchaseOrderStatus.ORDERED);

        return new DashboardDtos.PurchaseDashboard(
                amenityRepository.countByActiveTrue(),
                amenityRepository.totalStockValue(),
                amenityRepository.countLowStock(),
                amenityRepository.countOutOfStock(),
                pendingPos,
                purchaseOrderRepository.countByStatus(PurchaseOrderStatus.RECEIVED),
                amenityRepository.findLowStock().stream().map(InventoryMapper::toResponse).toList(),
                purchaseOrderRepository.findByStatusInOrderByOrderDateDesc(List.of(
                                PurchaseOrderStatus.PENDING_APPROVAL,
                                PurchaseOrderStatus.APPROVED,
                                PurchaseOrderStatus.ORDERED))
                        .stream().limit(8).map(PurchaseMapper::toResponse).toList(),
                transactionRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(10)
                        .map(InventoryMapper::toResponse).toList());
    }

    // ---------------------------------------------------------------- helpers

    private BookingDtos.BookingResponse bookingResponse(Booking b) {
        return BookingMapper.toResponse(b,
                checkInRepository.existsByBookingId(b.getId()),
                billRepository.existsByBookingId(b.getId()));
    }

    private List<DashboardDtos.ChartPoint> monthlyRevenueTrend() {
        YearMonth current = YearMonth.now();
        LocalDateTime from = current.minusMonths(11).atDay(1).atStartOfDay();
        Map<String, BigDecimal> byMonth = new HashMap<>();
        for (Object[] row : paymentRepository.monthlyRevenue(from)) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            byMonth.put(year + "-" + month, (BigDecimal) row[2]);
        }
        List<DashboardDtos.ChartPoint> points = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            BigDecimal value = byMonth.getOrDefault(ym.getYear() + "-" + ym.getMonthValue(), BigDecimal.ZERO);
            points.add(new DashboardDtos.ChartPoint(ym.atDay(1).format(MONTH_LABEL), value));
        }
        return points;
    }

    private List<DashboardDtos.ChartPoint> occupancyByRoomType() {
        return roomRepository.occupancyByRoomType().stream()
                .map(row -> {
                    long total = ((Number) row[1]).longValue();
                    long occupied = row[2] == null ? 0 : ((Number) row[2]).longValue();
                    BigDecimal pct = total == 0 ? BigDecimal.ZERO
                            : BigDecimal.valueOf(occupied * 100.0 / total).setScale(1, RoundingMode.HALF_UP);
                    return new DashboardDtos.ChartPoint((String) row[0], pct);
                }).toList();
    }

    private List<DashboardDtos.ChartPoint> bookingTrend() {
        YearMonth current = YearMonth.now();
        LocalDate from = current.minusMonths(5).atDay(1);
        Map<String, BigDecimal> byMonth = new HashMap<>();
        for (Object[] row : bookingRepository.monthlyBookingTrend(from)) {
            int year = ((Number) row[0]).intValue();
            int month = ((Number) row[1]).intValue();
            byMonth.put(year + "-" + month, BigDecimal.valueOf(((Number) row[2]).longValue()));
        }
        List<DashboardDtos.ChartPoint> points = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            points.add(new DashboardDtos.ChartPoint(ym.atDay(1).format(MONTH_LABEL),
                    byMonth.getOrDefault(ym.getYear() + "-" + ym.getMonthValue(), BigDecimal.ZERO)));
        }
        return points;
    }

    private List<DashboardDtos.ChartPoint> revenueByRoomType() {
        LocalDateTime from = YearMonth.now().minusMonths(11).atDay(1).atStartOfDay();
        LocalDateTime to = LocalDate.now().plusDays(1).atStartOfDay();
        return billRepository.revenueByRoomType(from, to).stream()
                .map(row -> new DashboardDtos.ChartPoint((String) row[0], (BigDecimal) row[1]))
                .toList();
    }

    private List<DashboardDtos.ChartPoint> bookingStatusDistribution() {
        return bookingRepository.countGroupedByStatus().stream()
                .map(row -> new DashboardDtos.ChartPoint(
                        ((BookingStatus) row[0]).name(),
                        BigDecimal.valueOf(((Number) row[1]).longValue())))
                .collect(Collectors.toList());
    }
}
