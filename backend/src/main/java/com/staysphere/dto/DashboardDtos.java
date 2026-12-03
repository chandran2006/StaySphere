package com.staysphere.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record ChartPoint(String label, BigDecimal value) {
    }

    public record AdminDashboard(
            long totalRooms,
            long availableRooms,
            long occupiedRooms,
            long reservedRooms,
            long maintenanceRooms,
            long cleaningRooms,
            long todaysCheckIns,
            long todaysCheckOuts,
            long totalGuests,
            BigDecimal todayRevenue,
            BigDecimal monthlyRevenue,
            BigDecimal outstandingAmount,
            long pendingHousekeepingTasks,
            long lowStockAmenities,
            long pendingPurchaseOrderCount,
            List<ChartPoint> monthlyRevenueTrend,
            List<ChartPoint> occupancyByRoomType,
            List<ChartPoint> bookingTrend,
            List<ChartPoint> revenueByRoomType,
            List<ChartPoint> bookingStatusDistribution,
            List<BookingDtos.BookingResponse> recentBookings,
            List<BookingDtos.BookingResponse> todaysArrivals,
            List<BookingDtos.BookingResponse> todaysDepartures,
            List<BillingDtos.PaymentResponse> recentPayments,
            List<InventoryDtos.AmenityResponse> lowStockAlerts,
            List<PurchaseDtos.PurchaseOrderResponse> pendingOrders,
            Map<String, Long> housekeepingOverview) {
    }

    public record ReceptionDashboard(
            long todaysArrivals,
            long todaysDepartures,
            long availableRooms,
            long occupiedRooms,
            long pendingReservations,
            BigDecimal todaysCollections,
            List<BookingDtos.BookingResponse> arrivals,
            List<BookingDtos.BookingResponse> departures,
            List<BookingDtos.BookingResponse> upcomingReservations,
            Map<String, Long> roomStatus,
            long guestsInHouse,
            long unpaidBills) {
    }

    public record HousekeepingDashboard(
            long totalTasks,
            long pendingTasks,
            long inProgressTasks,
            long completedTasks,
            long assignedTasks,
            long roomsAwaitingCleaning,
            long openMaintenanceRequests,
            List<HousekeepingDtos.TaskResponse> tasks,
            List<HousekeepingDtos.MaintenanceResponse> maintenanceRequests,
            RoomDtos.RoomSummary roomSummary) {
    }

    public record PurchaseDashboard(
            long totalAmenities,
            BigDecimal totalStockValue,
            long lowStockItems,
            long outOfStockItems,
            long pendingPurchaseOrders,
            long receivedOrders,
            List<InventoryDtos.AmenityResponse> lowStockAlerts,
            List<PurchaseDtos.PurchaseOrderResponse> pendingOrders,
            List<InventoryDtos.InventoryTxnResponse> recentTransactions) {
    }
}
