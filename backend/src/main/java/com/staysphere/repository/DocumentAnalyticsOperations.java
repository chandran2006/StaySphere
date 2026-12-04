package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.Room;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Reports, dashboard figures and stock movements that previously ran as JPQL
 * aggregate queries or row-locked updates.
 *
 * <p>Implemented by {@link DocumentAnalyticsOperationsImpl}. Rollups over a
 * referenced document are computed in the application after a single indexed read;
 * the dataset of one hotel is small and this keeps the result identical to the SQL
 * version without multi-collection {@code $lookup} pipelines. Stock changes use
 * atomic {@code findAndModify} operations, so concurrent movements cannot lose an
 * update even without a transaction.</p>
 */
public interface DocumentAnalyticsOperations {

    /** Rows of {BookingStatus, count}. */
    List<Object[]> countBookingsGroupedByStatus();

    /** Rows of {year, month, count} for check-ins on or after {@code from}. */
    List<Object[]> monthlyBookingTrend(LocalDate from);

    long countCompletedStaysByGuest(Long guestId);

    long countActiveBookingsForGuest(Long guestId);

    /** Rows of {guestId, checkedOutStays} for guests with more than one completed stay. */
    List<Object[]> repeatGuests();

    /** Rows of {roomTypeName, totalRooms, occupiedRooms}. */
    List<Object[]> occupancyByRoomType();

    /** Rows of {roomTypeName, sumBilled} for invoices issued in the range. */
    List<Object[]> revenueByRoomType(LocalDateTime from, LocalDateTime to);

    BigDecimal totalOutstanding();

    BigDecimal totalStockValue();

    List<Amenity> findLowStock();

    List<Amenity> findOutOfStock();

    long countLowStock();

    long countOutOfStock();

    /** Rooms free for the range, excluding OUT_OF_SERVICE rooms. */
    List<Room> findAvailable(LocalDate checkIn, LocalDate checkOut);

    List<Room> findAvailableByType(LocalDate checkIn, LocalDate checkOut, Long roomTypeId);

    long countByRoomTypeId(Long roomTypeId);

    /** Rows of {TaskStatus, count}. */
    List<Object[]> countTasksGroupedByStatus();

    /** Rows of {staffId, totalTasks, completedTasks}. */
    List<Object[]> staffCompletionStats();

    long countOpenForRoom(Long roomId);

    List<HousekeepingTask> openTasksForRooms(List<Long> roomIds);

    BigDecimal sumBetween(LocalDateTime from, LocalDateTime to);

    /** Rows of {year, month, sumCollected}. */
    List<Object[]> monthlyRevenue(LocalDateTime from);

    /** Rows of {PaymentMethod, sumCollected}. */
    List<Object[]> revenueByMethod(LocalDateTime from, LocalDateTime to);

    BigDecimal totalSpendingByGuest(Long guestId);

    /** Rows of {vendorName, orderCount, sumOrdered}. */
    List<Object[]> purchaseTotalsByVendor();

    /** Atomically adds stock; returns the updated document. */
    Amenity applyStockIn(Long amenityId, BigDecimal quantity, BigDecimal unitCost);

    /** Atomically removes stock only when enough is available; returns the updated document. */
    Amenity applyStockOut(Long amenityId, BigDecimal quantity);
}
