package com.staysphere.repository;

import com.staysphere.entity.Bill;
import com.staysphere.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long>, JpaSpecificationExecutor<Bill> {

    Optional<Bill> findByBookingId(Long bookingId);

    boolean existsByBookingId(Long bookingId);

    Optional<Bill> findByBillNumber(String billNumber);

    /** Serialises concurrent payment postings against the same bill. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bill b where b.id = :id")
    Optional<Bill> findByIdForUpdate(@Param("id") Long id);

    long countByPaymentStatus(PaymentStatus status);

    List<Bill> findTop8ByOrderByGeneratedAtDesc();

    List<Bill> findByGeneratedAtBetweenOrderByGeneratedAtAsc(LocalDateTime from, LocalDateTime to);

    @Query("select coalesce(sum(b.balanceDue), 0) from Bill b where b.paymentStatus <> com.staysphere.enums.PaymentStatus.PAID")
    BigDecimal totalOutstanding();

    @Query("""
            select b.booking.room.roomType.typeName, coalesce(sum(b.grandTotal), 0)
            from Bill b
            where b.generatedAt >= :from and b.generatedAt < :to
            group by b.booking.room.roomType.typeName
            """)
    List<Object[]> revenueByRoomType(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(b.grandTotal), 0) from Bill b
            where b.generatedAt >= :from and b.generatedAt < :to
            """)
    BigDecimal revenueBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
