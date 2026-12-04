package com.staysphere.repository;

import com.staysphere.entity.Booking;
import com.staysphere.enums.BookingStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations, DocumentLockOperations {

    Optional<Booking> findByBookingRef(String bookingRef);

    boolean existsByBookingRef(String bookingRef);

    long countByStatus(BookingStatus status);

    long countByCheckInDateAndStatus(LocalDate date, BookingStatus status);

    long countByCheckOutDateAndStatus(LocalDate date, BookingStatus status);

    List<Booking> findTop8ByOrderByCreatedAtDesc();

    List<Booking> findTop10ByStatusAndCheckInDateAfterOrderByCheckInDateAsc(BookingStatus status, LocalDate date);

    List<Booking> findByCheckInDateAndStatusOrderByBookingRef(LocalDate date, BookingStatus status);

    List<Booking> findByCheckOutDateAndStatusOrderByBookingRef(LocalDate date, BookingStatus status);

    /**
     * Overlap follows existing_check_in &lt; requested_check_out AND
     * existing_check_out &gt; requested_check_in, only for statuses that hold the
     * room. A null {@code excludeId} matches every document ({@code $ne: null}).
     */
    @Query("{ 'room.$id': ?0, "
            + "'status': { $in: ['PENDING', 'CONFIRMED', 'CHECKED_IN'] }, "
            + "'checkInDate': { $lt: ?2 }, "
            + "'checkOutDate': { $gt: ?1 }, "
            + "'_id': { $ne: ?3 } }")
    List<Booking> findOverlapping(Long roomId, LocalDate checkIn, LocalDate checkOut, Long excludeId);

    @Query(value = "{ 'checkInDate': { $gte: ?0, $lte: ?1 } }", sort = "{ 'checkInDate': 1 }")
    List<Booking> findForPeriod(LocalDate from, LocalDate to);

    @Query(value = "{ 'guest.$id': ?0 }", sort = "{ 'checkInDate': -1 }")
    List<Booking> findByGuestIdOrderByCheckInDateDesc(Long guestId);
}
