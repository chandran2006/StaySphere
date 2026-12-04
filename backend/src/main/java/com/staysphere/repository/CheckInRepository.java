package com.staysphere.repository;

import com.staysphere.entity.CheckIn;
import com.staysphere.enums.CheckInStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CheckInRepository extends MongoRepository<CheckIn, Long> {

    @Query("{ 'booking.$id': ?0 }")
    Optional<CheckIn> findByBookingId(Long bookingId);

    @Query(value = "{ 'booking.$id': ?0 }", count = true)
    long countByBookingId(Long bookingId);

    default boolean existsByBookingId(Long bookingId) {
        return countByBookingId(bookingId) > 0;
    }

    long countByStatus(CheckInStatus status);

    @Query(value = "{ 'status': ?0 }", sort = "{ 'actualCheckIn': -1 }")
    List<CheckIn> findByStatusOrdered(CheckInStatus status);

    @Query(value = "{ 'status': ?0 }", sort = "{ 'actualCheckIn': -1 }")
    Page<CheckIn> findByStatus(CheckInStatus status, Pageable pageable);
}
