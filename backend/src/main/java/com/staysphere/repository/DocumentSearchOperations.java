package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import com.staysphere.entity.AuditLog;
import com.staysphere.entity.Bill;
import com.staysphere.entity.Booking;
import com.staysphere.entity.Guest;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.InventoryTransaction;
import com.staysphere.entity.PurchaseOrder;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

/**
 * Optional filter combinations for the list screens.
 *
 * <p>Replaces the JPA {@code Specification} objects that were built in the services.
 * Implemented by {@link DocumentSearchOperationsImpl} on top of {@code MongoTemplate},
 * because a single derived query method cannot express "any subset of these filters".
 * Reference fields ({@code guest}, {@code room}, ...) are matched through their
 * {@code $id} so no extra round trip is needed for the filter itself.</p>
 */
public interface DocumentSearchOperations {

    Page<Room> searchRooms(String query, RoomStatus status, Long roomTypeId, Integer floor,
                           Pageable pageable);

    Page<Booking> searchBookings(BookingStatus status, Long guestId, Long roomId,
                                 LocalDate from, LocalDate to, String query, Pageable pageable);

    Page<Guest> searchGuests(String query, Boolean active, Pageable pageable);

    Page<Bill> searchBills(PaymentStatus status, String query, Pageable pageable);

    Page<Amenity> searchAmenities(String query, Boolean lowStock, Boolean active, Pageable pageable);

    Page<HousekeepingTask> searchTasks(TaskStatus status, Priority priority, Long roomId,
                                       Long staffId, boolean mineOnly, Long myStaffId,
                                       Pageable pageable);

    Page<PurchaseOrder> searchPurchaseOrders(PurchaseOrderStatus status, Long vendorId,
                                             String query, Pageable pageable);

    Page<Staff> searchStaff(String query, String department, Boolean active, Pageable pageable);

    Page<Vendor> searchVendors(String query, VendorStatus status, Pageable pageable);

    Page<AuditLog> searchAuditLogs(String search, String action, LocalDate from, LocalDate to,
                                  Pageable pageable);

    Page<User> searchUsers(String search, AccountStatus status, String role, Pageable pageable);

    Page<InventoryTransaction> searchInventoryTransactions(Long amenityId, Pageable pageable);

    /** Admins see every task; staff see their own plus unassigned pending work. */
    List<HousekeepingTask> visibleTasks(Long staffId, boolean admin, Pageable pageable);
}
