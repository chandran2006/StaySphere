package com.staysphere.repository;

import com.staysphere.entity.Guest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Long>, JpaSpecificationExecutor<Guest> {

    Optional<Guest> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByIdProofNumber(String idProofNumber);

    long countByActiveTrue();

    /** Total amount paid across all of a guest's bills (function GET_GUEST_TOTAL_SPENDING equivalent). */
    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.bill.guest.id = :guestId
            """)
    BigDecimal totalSpendingByGuest(@Param("guestId") Long guestId);
}
