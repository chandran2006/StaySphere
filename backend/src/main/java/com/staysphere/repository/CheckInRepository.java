package com.staysphere.repository;

import com.staysphere.entity.CheckIn;
import com.staysphere.enums.CheckInStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CheckInRepository extends JpaRepository<CheckIn, Long>, JpaSpecificationExecutor<CheckIn> {

    Optional<CheckIn> findByBookingId(Long bookingId);

    boolean existsByBookingId(Long bookingId);

    long countByStatus(CheckInStatus status);

    @Query("select c from CheckIn c where c.status = :status order by c.actualCheckIn desc")
    List<CheckIn> findByStatusOrdered(@Param("status") CheckInStatus status);
}
