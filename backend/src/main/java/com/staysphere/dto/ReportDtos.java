package com.staysphere.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record NamedAmount(String label, BigDecimal amount) {
    }

    public record OccupancyRow(
            String roomType,
            long totalRooms,
            long available,
            long occupied,
            long reserved,
            long cleaning,
            long maintenance,
            BigDecimal occupancyPercent) {
    }

    public record OccupancyReport(
            LocalDate from,
            LocalDate to,
            LocalDateTime generatedAt,
            long totalRooms,
            long occupiedRooms,
            long availableRooms,
            BigDecimal occupancyPercent,
            List<OccupancyRow> rows) {
    }

    public record RevenuePoint(LocalDate date, BigDecimal collected, BigDecimal billed) {
    }

    public record RevenueReport(
            LocalDate from,
            LocalDate to,
            LocalDateTime generatedAt,
            BigDecimal totalCollected,
            BigDecimal totalBilled,
            BigDecimal taxCollected,
            BigDecimal outstanding,
            List<RevenuePoint> daily,
            List<NamedAmount> byRoomType,
            List<NamedAmount> byMethod) {
    }

    public record BookingReport(
            LocalDate from,
            LocalDate to,
            LocalDateTime generatedAt,
            long totalBookings,
            long cancelled,
            long completed,
            long checkedIn,
            BigDecimal totalValue,
            List<BookingDtos.BookingResponse> bookings,
            List<NamedAmount> statusDistribution) {
    }

    public record InventoryReport(
            LocalDateTime generatedAt,
            BigDecimal totalStockValue,
            long totalAmenities,
            long lowStockCount,
            long outOfStockCount,
            List<InventoryDtos.AmenityResponse> amenities,
            List<InventoryDtos.InventoryTxnResponse> recentTransactions) {
    }

    public record StaffStat(
            Long staffId,
            String staffName,
            long totalTasks,
            long completedTasks,
            BigDecimal completionRate) {
    }

    public record HousekeepingReport(
            LocalDate from,
            LocalDate to,
            LocalDateTime generatedAt,
            long totalTasks,
            long completedTasks,
            long openTasks,
            List<NamedAmount> statusDistribution,
            List<StaffStat> staffStats) {
    }

    public record VendorSpendRow(
            String vendorName,
            long orders,
            BigDecimal totalAmount,
            BigDecimal receivedAmount) {
    }

    public record VendorReport(
            LocalDateTime generatedAt,
            BigDecimal grandTotal,
            List<VendorSpendRow> rows) {
    }
}
