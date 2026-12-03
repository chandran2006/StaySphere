package com.staysphere.demo;

import com.staysphere.dto.*;
import com.staysphere.enums.*;
import com.staysphere.service.DashboardService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Demo-profile DashboardService: returns rich static data for all four dashboards.
 * No database access.
 */
@Service
@Profile("demo")
@Primary
public class DemoDashboardService extends DashboardService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMM yy");

    public DemoDashboardService() {
        super(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public DashboardDtos.AdminDashboard admin() {
        LocalDate today = LocalDate.now();
        return new DashboardDtos.AdminDashboard(
                120, 78, 28, 8, 3, 3,
                5, 4,
                20,
                new BigDecimal("42500.00"),
                new BigDecimal("1285000.00"),
                new BigDecimal("38400.00"),
                6, 3, 2,
                monthlyRevenueTrend(),
                occupancyByType(),
                bookingTrend(),
                revenueByType(),
                bookingStatusDist(),
                recentBookings(today),
                todaysArrivals(today),
                todaysDepartures(today),
                recentPayments(today),
                lowStockAlerts(),
                pendingOrders(today),
                housekeepingOverview());
    }

    @Override
    public DashboardDtos.ReceptionDashboard reception() {
        LocalDate today = LocalDate.now();
        Map<String, Long> roomStatus = new LinkedHashMap<>();
        roomStatus.put("AVAILABLE", 78L);
        roomStatus.put("OCCUPIED", 28L);
        roomStatus.put("RESERVED", 8L);
        roomStatus.put("CLEANING", 3L);
        roomStatus.put("MAINTENANCE", 3L);
        return new DashboardDtos.ReceptionDashboard(
                5, 4, 78, 28, 12,
                new BigDecimal("42500.00"),
                todaysArrivals(today),
                todaysDepartures(today),
                upcomingReservations(today),
                roomStatus,
                28L, 3L);
    }

    @Override
    public DashboardDtos.HousekeepingDashboard housekeeping() {
        return new DashboardDtos.HousekeepingDashboard(
                18, 4, 2, 10, 2, 3, 1,
                housekeepingTasks(),
                maintenanceRequests(),
                roomSummary());
    }

    @Override
    public DashboardDtos.PurchaseDashboard purchase() {
        return new DashboardDtos.PurchaseDashboard(
                12,
                new BigDecimal("284500.00"),
                3, 1, 2, 8,
                lowStockAlerts(),
                pendingOrders(LocalDate.now()),
                recentInventoryTxns());
    }

    // ---------------------------------------------------------------- helpers

    private List<DashboardDtos.ChartPoint> monthlyRevenueTrend() {
        YearMonth current = YearMonth.now();
        long[] values = {820000, 940000, 1050000, 890000, 1120000, 1380000,
                1250000, 980000, 1100000, 1320000, 1180000, 1285000};
        List<DashboardDtos.ChartPoint> pts = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            pts.add(new DashboardDtos.ChartPoint(
                    current.minusMonths(i).atDay(1).format(MONTH_FMT),
                    BigDecimal.valueOf(values[11 - i])));
        }
        return pts;
    }

    private List<DashboardDtos.ChartPoint> occupancyByType() {
        return List.of(
                new DashboardDtos.ChartPoint("Standard", new BigDecimal("72.5")),
                new DashboardDtos.ChartPoint("Deluxe",   new BigDecimal("68.3")),
                new DashboardDtos.ChartPoint("Premium",  new BigDecimal("83.3")),
                new DashboardDtos.ChartPoint("Suite",    new BigDecimal("66.7")));
    }

    private List<DashboardDtos.ChartPoint> bookingTrend() {
        YearMonth current = YearMonth.now();
        long[] values = {42, 38, 55, 47, 61, 58};
        List<DashboardDtos.ChartPoint> pts = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            pts.add(new DashboardDtos.ChartPoint(
                    current.minusMonths(i).atDay(1).format(MONTH_FMT),
                    BigDecimal.valueOf(values[5 - i])));
        }
        return pts;
    }

    private List<DashboardDtos.ChartPoint> revenueByType() {
        return List.of(
                new DashboardDtos.ChartPoint("Standard", new BigDecimal("385000")),
                new DashboardDtos.ChartPoint("Deluxe",   new BigDecimal("420000")),
                new DashboardDtos.ChartPoint("Premium",  new BigDecimal("312000")),
                new DashboardDtos.ChartPoint("Suite",    new BigDecimal("168000")));
    }

    private List<DashboardDtos.ChartPoint> bookingStatusDist() {
        return List.of(
                new DashboardDtos.ChartPoint("CONFIRMED",    BigDecimal.valueOf(12)),
                new DashboardDtos.ChartPoint("CHECKED_IN",   BigDecimal.valueOf(28)),
                new DashboardDtos.ChartPoint("CHECKED_OUT",  BigDecimal.valueOf(48)),
                new DashboardDtos.ChartPoint("CANCELLED",    BigDecimal.valueOf(4)));
    }

    private Map<String, Long> housekeepingOverview() {
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("PENDING", 4L); m.put("ASSIGNED", 2L);
        m.put("IN_PROGRESS", 2L); m.put("COMPLETED", 10L);
        return m;
    }

    private List<BookingDtos.BookingResponse> recentBookings(LocalDate today) {
        return List.of(
                booking(1L, "SS-20241201-0001", 1L, "Rahul Sharma",    "9843012345", 1L, "101", "Standard", today.minusDays(1), today.plusDays(2),  BookingStatus.CHECKED_IN,  "2500.00", 3),
                booking(2L, "SS-20241201-0002", 2L, "Divya Prakash",   "9843112345", 2L, "102", "Standard", today.minusDays(1), today.plusDays(2),  BookingStatus.CHECKED_IN,  "2500.00", 3),
                booking(3L, "SS-20241201-0003", 3L, "Karthik Raja",    "9843212345", 21L,"201", "Deluxe",   today,             today.plusDays(2),  BookingStatus.CONFIRMED,   "4200.00", 2),
                booking(4L, "SS-20241201-0004", 4L, "Meena Kumari",    "9843312345", 22L,"202", "Deluxe",   today,             today.plusDays(3),  BookingStatus.CONFIRMED,   "4200.00", 3),
                booking(5L, "SS-20241201-0005", 5L, "Ashwin Kumar",    "9843412345", 41L,"401", "Deluxe",   today.plusDays(3), today.plusDays(5),  BookingStatus.CONFIRMED,   "4200.00", 2),
                booking(6L, "SS-20241130-0006", 6L, "Sneha Iyer",      "9843512345", 61L,"501", "Premium",  today.minusDays(2),today,             BookingStatus.CHECKED_OUT, "6000.00", 2),
                booking(7L, "SS-20241130-0007", 7L, "Vikram Nair",     "9843612345", 62L,"502", "Premium",  today.minusDays(2),today,             BookingStatus.CHECKED_OUT, "6000.00", 2),
                booking(8L, "SS-20241201-0008", 8L, "Ananya Reddy",    "9843712345", 3L, "103", "Standard", today.minusDays(1),today.plusDays(2), BookingStatus.CHECKED_IN,  "2500.00", 3));
    }

    private List<BookingDtos.BookingResponse> todaysArrivals(LocalDate today) {
        return List.of(
                booking(3L, "SS-20241201-0003", 3L, "Karthik Raja",  "9843212345", 21L,"201","Deluxe",  today, today.plusDays(2), BookingStatus.CONFIRMED, "4200.00", 2),
                booking(4L, "SS-20241201-0004", 4L, "Meena Kumari",  "9843312345", 22L,"202","Deluxe",  today, today.plusDays(3), BookingStatus.CONFIRMED, "4200.00", 3),
                booking(9L, "SS-20241201-0009", 9L, "Manoj Pillai",  "9843812345", 23L,"203","Deluxe",  today, today.plusDays(2), BookingStatus.CONFIRMED, "4200.00", 2));
    }

    private List<BookingDtos.BookingResponse> todaysDepartures(LocalDate today) {
        return List.of(
                booking(6L, "SS-20241130-0006", 6L, "Sneha Iyer",   "9843512345", 61L,"501","Premium", today.minusDays(2), today, BookingStatus.CHECKED_IN, "6000.00", 2),
                booking(7L, "SS-20241130-0007", 7L, "Vikram Nair",  "9843612345", 62L,"502","Premium", today.minusDays(2), today, BookingStatus.CHECKED_IN, "6000.00", 2),
                booking(10L,"SS-20241130-0010",10L, "Lakshmi V",    "9843912345", 63L,"503","Premium", today.minusDays(3), today, BookingStatus.CHECKED_IN, "6000.00", 3),
                booking(11L,"SS-20241130-0011",11L, "Sanjay Gupta", "9844012345", 64L,"504","Premium", today.minusDays(2), today, BookingStatus.CHECKED_IN, "6000.00", 2));
    }

    private List<BookingDtos.BookingResponse> upcomingReservations(LocalDate today) {
        return List.of(
                booking(5L, "SS-20241201-0005", 5L, "Ashwin Kumar",   "9843412345", 41L,"401","Deluxe",  today.plusDays(3), today.plusDays(5),  BookingStatus.CONFIRMED, "4200.00", 2),
                booking(12L,"SS-20241201-0012",12L, "Pooja Mehta",    "9844112345", 42L,"402","Deluxe",  today.plusDays(4), today.plusDays(7),  BookingStatus.CONFIRMED, "4200.00", 3),
                booking(13L,"SS-20241201-0013",13L, "Ravi Chandran",  "9844212345", 43L,"403","Deluxe",  today.plusDays(5), today.plusDays(8),  BookingStatus.CONFIRMED, "4200.00", 3),
                booking(14L,"SS-20241201-0014",14L, "Nithya Suresh",  "9844312345", 81L,"601","Suite",   today.plusDays(6), today.plusDays(9),  BookingStatus.CONFIRMED, "9500.00", 3),
                booking(15L,"SS-20241201-0015",15L, "Ganesh S",       "9844412345", 82L,"602","Suite",   today.plusDays(7), today.plusDays(10), BookingStatus.CONFIRMED, "9500.00", 3));
    }

    private List<BillingDtos.PaymentResponse> recentPayments(LocalDate today) {
        return List.of(
                payment(1L, 1L, "INV-20241201-0001", "18900.00", PaymentMethod.CARD,   today.atTime(9, 15)),
                payment(2L, 2L, "INV-20241201-0002", "9450.00",  PaymentMethod.UPI,    today.atTime(9, 40)),
                payment(3L, 6L, "INV-20241130-0006", "13440.00", PaymentMethod.CASH,   today.atTime(10, 5)),
                payment(4L, 7L, "INV-20241130-0007", "13440.00", PaymentMethod.CARD,   today.atTime(10, 20)),
                payment(5L, 3L, "INV-20241201-0003", "9408.00",  PaymentMethod.UPI,    today.atTime(11, 0)),
                payment(6L, 4L, "INV-20241201-0004", "14112.00", PaymentMethod.CARD,   today.atTime(11, 30)));
    }

    private List<InventoryDtos.AmenityResponse> lowStockAlerts() {
        return List.of(
                amenity(7L,  "Cleaning Liquid", "Litre",  "18",  "25",  "320.00"),
                amenity(12L, "Hand Sanitizer",  "Bottle", "0",   "40",  "85.00"),
                amenity(3L,  "Conditioner",     "Bottle", "45",  "50",  "110.00"));
    }

    private List<PurchaseDtos.PurchaseOrderResponse> pendingOrders(LocalDate today) {
        return List.of(
                po(2L, "PO-SEED-0002", 2L, "Ooty Fresh Laundry Services",
                        today.minusDays(2), PurchaseOrderStatus.PENDING_APPROVAL, "14280.00"),
                po(3L, "PO-SEED-0003", 3L, "Blue Mountain Traders",
                        today.minusDays(1), PurchaseOrderStatus.APPROVED, "16400.00"));
    }

    private List<InventoryDtos.InventoryTxnResponse> recentInventoryTxns() {
        LocalDate today = LocalDate.now();
        return List.of(
                txn(1L, 1L, "Bath Soap",    InventoryTxnType.STOCK_OUT, "10", "18.00", "310", today.atTime(8, 0)),
                txn(2L, 4L, "Towels",       InventoryTxnType.STOCK_OUT, "8",  "210.00","252", today.atTime(8, 5)),
                txn(3L, 8L, "Bedsheets",    InventoryTxnType.STOCK_OUT, "6",  "650.00","234", today.atTime(8, 10)),
                txn(4L, 5L, "Toilet Paper", InventoryTxnType.STOCK_OUT, "20", "12.00", "390", today.atTime(8, 15)),
                txn(5L, 2L, "Shampoo",      InventoryTxnType.STOCK_OUT, "5",  "95.00", "175", today.atTime(8, 20)));
    }

    private List<HousekeepingDtos.TaskResponse> housekeepingTasks() {
        LocalDate today = LocalDate.now();
        return List.of(
                task(1L, 61L, "501", "Premium", 2L, "Lakshmi Narayanan", "Checkout cleaning",         Priority.HIGH,   TaskStatus.ASSIGNED,     today, today, null),
                task(2L, 62L, "502", "Premium", null, null,              "Checkout cleaning",         Priority.HIGH,   TaskStatus.PENDING,      today, today, null),
                task(3L, 76L, "516", "Premium", 3L, "Selvi Murugan",    "Bathroom deep clean",        Priority.HIGH,   TaskStatus.IN_PROGRESS,  today, today, null),
                task(4L, 71L, "511", "Premium", 2L, "Lakshmi Narayanan","Deep cleaning",              Priority.MEDIUM, TaskStatus.COMPLETED,    today.minusDays(1), today.minusDays(1), today.minusDays(1).atTime(16, 0)),
                task(5L, 72L, "512", "Premium", 3L, "Selvi Murugan",    "Deep cleaning",              Priority.LOW,    TaskStatus.COMPLETED,    today.minusDays(2), today.minusDays(2), today.minusDays(2).atTime(15, 30)),
                task(6L, 1L,  "101", "Standard",2L, "Lakshmi Narayanan","Linen change and tidy",      Priority.LOW,    TaskStatus.PENDING,      today, today, null),
                task(7L, 2L,  "102", "Standard",null,null,               "Linen change and tidy",     Priority.LOW,    TaskStatus.PENDING,      today, today, null));
    }

    private List<HousekeepingDtos.MaintenanceResponse> maintenanceRequests() {
        return List.of(
                maintenance(1L, 81L, "601", "Geyser not heating; bathroom tap leaking",
                        Priority.HIGH, MaintenanceStatus.OPEN, LocalDateTime.now().minusHours(4)));
    }

    private RoomDtos.RoomSummary roomSummary() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        byStatus.put("AVAILABLE",   78L);
        byStatus.put("OCCUPIED",    28L);
        byStatus.put("RESERVED",    8L);
        byStatus.put("CLEANING",    3L);
        byStatus.put("MAINTENANCE", 3L);
        List<RoomDtos.RoomTypeResponse> types = List.of(
                new RoomDtos.RoomTypeResponse(1L, "Standard", "Cosy valley-view room", new BigDecimal("2500.00"), 2, "Wi-Fi, LED TV, Tea/coffee kit", 60),
                new RoomDtos.RoomTypeResponse(2L, "Deluxe",   "Spacious balcony room",  new BigDecimal("4200.00"), 3, "Wi-Fi, LED TV, Mini bar, Balcony", 36),
                new RoomDtos.RoomTypeResponse(3L, "Premium",  "Fireplace valley deck",  new BigDecimal("6000.00"), 4, "Wi-Fi, Fireplace, Valley deck", 18),
                new RoomDtos.RoomTypeResponse(4L, "Suite",    "Two-room butler suite",  new BigDecimal("9500.00"), 5, "Wi-Fi, Living room, Butler service", 6));
        return new RoomDtos.RoomSummary(120L, byStatus, types);
    }

    // ---------------------------------------------------------------- factory helpers

    private BookingDtos.BookingResponse booking(Long id, String ref, Long guestId, String guestName,
            String phone, Long roomId, String roomNum, String roomType,
            LocalDate ci, LocalDate co, BookingStatus status, String nightly, int nights) {
        BigDecimal n = new BigDecimal(nightly);
        BigDecimal total = n.multiply(BigDecimal.valueOf(nights));
        return new BookingDtos.BookingResponse(id, ref, guestId, guestName, phone,
                roomId, roomNum, roomType, ci.minusDays(5), ci, co,
                2, 0, status, n, nights, total, "NORMAL", null,
                status == BookingStatus.CHECKED_IN || status == BookingStatus.CHECKED_OUT,
                status == BookingStatus.CHECKED_OUT,
                ci.minusDays(5).atTime(10, 0));
    }

    private BillingDtos.PaymentResponse payment(Long id, Long billId, String billNum,
            String amount, PaymentMethod method, LocalDateTime paidAt) {
        return new BillingDtos.PaymentResponse(id, billId, billNum,
                new BigDecimal(amount), method, "DEMO-" + id, paidAt, "reception", "Demo payment");
    }

    private InventoryDtos.AmenityResponse amenity(Long id, String name, String unit,
            String stock, String reorder, String cost) {
        BigDecimal s = new BigDecimal(stock);
        BigDecimal r = new BigDecimal(reorder);
        BigDecimal c = new BigDecimal(cost);
        return new InventoryDtos.AmenityResponse(id, name, unit, s, r, c,
                s.multiply(c), s.compareTo(r) < 0, s.compareTo(BigDecimal.ZERO) == 0,
                true, LocalDateTime.now().minusHours(2));
    }

    private PurchaseDtos.PurchaseOrderResponse po(Long id, String num, Long vendorId,
            String vendorName, LocalDate orderDate, PurchaseOrderStatus status, String total) {
        return new PurchaseDtos.PurchaseOrderResponse(id, num, vendorId, vendorName,
                orderDate, orderDate.plusDays(5), status, new BigDecimal(total),
                "purchase", null, null, null, "Seasonal stock replenishment",
                List.of(), orderDate.atTime(9, 0));
    }

    private InventoryDtos.InventoryTxnResponse txn(Long id, Long amenityId, String amenityName,
            InventoryTxnType type, String qty, String cost, String balance, LocalDateTime at) {
        return new InventoryDtos.InventoryTxnResponse(id, amenityId, amenityName, type,
                new BigDecimal(qty), new BigDecimal(cost), new BigDecimal(balance),
                "HOUSEKEEPING", null, "Daily room service", "housekeeping", at);
    }

    private HousekeepingDtos.TaskResponse task(Long id, Long roomId, String roomNum, String roomType,
            Long staffId, String staffName, String desc, Priority priority, TaskStatus status,
            LocalDate assigned, LocalDate due, LocalDateTime completed) {
        return new HousekeepingDtos.TaskResponse(id, roomId, roomNum, roomType,
                staffId, staffName, desc, priority, status, assigned, due, completed,
                null, assigned.atTime(8, 0));
    }

    private HousekeepingDtos.MaintenanceResponse maintenance(Long id, Long roomId, String roomNum,
            String issue, Priority priority, MaintenanceStatus status, LocalDateTime reportedAt) {
        return new HousekeepingDtos.MaintenanceResponse(id, roomId, roomNum, issue,
                priority, status, "housekeeping", reportedAt, null, null);
    }
}
