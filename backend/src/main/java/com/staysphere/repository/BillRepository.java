package com.staysphere.repository;

import com.staysphere.entity.Bill;
import com.staysphere.enums.PaymentStatus;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BillRepository extends MongoRepository<Bill, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations, DocumentLockOperations {

    @Query("{ 'booking.$id': ?0 }")
    Optional<Bill> findByBookingId(Long bookingId);

    /** MongoDB has no {@code exists} derivation over references, so count and compare. */
    @Query(value = "{ 'booking.$id': ?0 }", count = true)
    long countByBookingId(Long bookingId);

    default boolean existsByBookingId(Long bookingId) {
        return countByBookingId(bookingId) > 0;
    }

    Optional<Bill> findByBillNumber(String billNumber);

    @Query(value = "{ 'guest.$id': ?0 }", sort = "{ 'generatedAt': -1 }")
    List<Bill> findByGuestId(Long guestId);

    @Query(value = "{ 'guest.$id': ?0, 'booking.$id': ?1 }", count = true)
    long countByGuestAndBooking(Long guestId, Long bookingId);

    long countByPaymentStatus(PaymentStatus status);

    List<Bill> findTop8ByOrderByGeneratedAtDesc();

    List<Bill> findByGeneratedAtBetweenOrderByGeneratedAtAsc(LocalDateTime from, LocalDateTime to);
}
