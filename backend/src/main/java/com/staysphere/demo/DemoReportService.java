package com.staysphere.demo;

import com.staysphere.dto.BookingDtos;
import com.staysphere.dto.ReportDtos;
import com.staysphere.enums.BookingStatus;
import com.staysphere.service.ReportService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Demo-profile ReportService: returns static summary data for all six reports.
 * No database access.
 */
@Service
@Profile("demo")
@Primary
public class DemoReportService extends ReportService {

    public DemoReportService() {
        super(null, null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public ReportDtos.OccupancyReport occupancy(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now() : from;
        LocalDate end   = to   == null ? start           : to;
        return new ReportDtos.OccupancyReport(start, end, LocalDateTime.now(),
                120, 28, 78, new BigDecimal("23.3"),
                List.of(
                    new ReportDtos.OccupancyRow("Standard", 60, 42, 12, 4, 1, 1, new BigDecimal("20.0")),
                    new ReportDtos.OccupancyRow("Deluxe",   36, 22, 10, 3, 1, 0, new BigDecimal("27.8")),
                    new ReportDtos.OccupancyRow("Premium",  18,  8,  5, 1, 1, 3, new BigDecimal("27.8")),
                    new ReportDtos.OccupancyRow("Suite",     6,  6,  1, 0, 0, 0, new BigDecimal("16.7"))
                ));
    }

    @Override
    public ReportDtos.RevenueReport revenue(LocalDate from, LocalDate to) {
        LocalDate end   = to   == null ? LocalDate.now()        : to;
        LocalDate start = from == null ? end.minusDays(29)      : from;
        return new ReportDtos.RevenueReport(start, end, LocalDateTime.now(),
                new BigDecimal("1285000.00"),
                new BigDecimal("1380000.00"),
                new BigDecimal("148800.00"),
                new BigDecimal("95000.00"),
                List.of(
                    new ReportDtos.RevenuePoint(start,            new BigDecimal("42500.00"), new BigDecimal("45000.00")),
                    new ReportDtos.RevenuePoint(start.plusDays(1),new BigDecimal("38000.00"), new BigDecimal("40000.00")),
                    new ReportDtos.RevenuePoint(start.plusDays(2),new BigDecimal("51000.00"), new BigDecimal("53000.00"))
                ),
                List.of(
                    new ReportDtos.NamedAmount("Standard", new BigDecimal("385000.00")),
                    new ReportDtos.NamedAmount("Deluxe",   new BigDecimal("420000.00")),
                    new ReportDtos.NamedAmount("Premium",  new BigDecimal("312000.00")),
                    new ReportDtos.NamedAmount("Suite",    new BigDecimal("168000.00"))
                ),
                List.of(
                    new ReportDtos.NamedAmount("CARD", new BigDecimal("642500.00")),
                    new ReportDtos.NamedAmount("UPI",  new BigDecimal("385500.00")),
                    new ReportDtos.NamedAmount("CASH", new BigDecimal("257000.00"))
                ));
    }

    @Override
    public ReportDtos.BookingReport bookings(LocalDate from, LocalDate to) {
        LocalDate end   = to   == null ? LocalDate.now()   : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        LocalDate today = LocalDate.now();
        List<BookingDtos.BookingResponse> rows = DemoDataStore.bookings(today);
        return new ReportDtos.BookingReport(start, end, LocalDateTime.now(),
                rows.size(), 2L, 4L, 5L,
                new BigDecimal("184200.00"),
                rows,
                List.of(
                    new ReportDtos.NamedAmount(BookingStatus.CONFIRMED.name(),    new BigDecimal("8")),
                    new ReportDtos.NamedAmount(BookingStatus.CHECKED_IN.name(),   new BigDecimal("5")),
                    new ReportDtos.NamedAmount(BookingStatus.CHECKED_OUT.name(),  new BigDecimal("4")),
                    new ReportDtos.NamedAmount(BookingStatus.CANCELLED.name(),    new BigDecimal("2"))
                ));
    }

    @Override
    public ReportDtos.InventoryReport inventory() {
        return new ReportDtos.InventoryReport(
                LocalDateTime.now(),
                DemoDataStore.AMENITIES.stream()
                        .map(a -> a.stockValue())
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                DemoDataStore.AMENITIES.size(),
                DemoDataStore.AMENITIES.stream().filter(a -> a.lowStock()).count(),
                DemoDataStore.AMENITIES.stream().filter(a -> a.outOfStock()).count(),
                DemoDataStore.AMENITIES,
                DemoDataStore.recentTransactions());
    }

    @Override
    public ReportDtos.HousekeepingReport housekeeping(LocalDate from, LocalDate to) {
        LocalDate end   = to   == null ? LocalDate.now()   : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        return new ReportDtos.HousekeepingReport(start, end, LocalDateTime.now(),
                18L, 10L, 8L,
                List.of(
                    new ReportDtos.NamedAmount("PENDING",     new BigDecimal("4")),
                    new ReportDtos.NamedAmount("ASSIGNED",    new BigDecimal("2")),
                    new ReportDtos.NamedAmount("IN_PROGRESS", new BigDecimal("2")),
                    new ReportDtos.NamedAmount("COMPLETED",   new BigDecimal("10"))
                ),
                List.of(
                    new ReportDtos.StaffStat(1L, "Kavitha Raman",    5L, 4L, new BigDecimal("80.0")),
                    new ReportDtos.StaffStat(2L, "Lakshmi Narayanan",6L, 5L, new BigDecimal("83.3")),
                    new ReportDtos.StaffStat(3L, "Selvi Murugan",    4L, 3L, new BigDecimal("75.0"))
                ));
    }

    @Override
    public ReportDtos.VendorReport vendors() {
        return new ReportDtos.VendorReport(LocalDateTime.now(),
                new BigDecimal("43160.00"),
                List.of(
                    new ReportDtos.VendorSpendRow("Nilgiri Home Supplies",         1L, new BigDecimal("3280.00"),  new BigDecimal("0.00")),
                    new ReportDtos.VendorSpendRow("Ooty Fresh Laundry Services",   1L, new BigDecimal("14280.00"), new BigDecimal("0.00")),
                    new ReportDtos.VendorSpendRow("Blue Mountain Traders",         1L, new BigDecimal("16400.00"), new BigDecimal("0.00")),
                    new ReportDtos.VendorSpendRow("Coimbatore Hospitality Mart",   1L, new BigDecimal("9200.00"),  new BigDecimal("9200.00")),
                    new ReportDtos.VendorSpendRow("Green Valley Eco Products",     0L, new BigDecimal("0.00"),     new BigDecimal("0.00"))
                ));
    }
}
