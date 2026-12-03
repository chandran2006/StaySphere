package com.staysphere.repository;

import com.staysphere.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByBillIdOrderByPaidAtDesc(Long billId);

    boolean existsByBillIdAndReferenceNo(Long billId, String referenceNo);

    Optional<Payment> findFirstByBillIdAndReferenceNo(Long billId, String referenceNo);

    List<Payment> findTop8ByOrderByPaidAtDesc();

    List<Payment> findByPaidAtBetweenOrderByPaidAtAsc(LocalDateTime from, LocalDateTime to);

    @Query("""
            select coalesce(sum(p.amount), 0) from Payment p
            where p.paidAt >= :from and p.paidAt < :to
            """)
    BigDecimal sumBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select year(p.paidAt), month(p.paidAt), coalesce(sum(p.amount), 0)
            from Payment p
            where p.paidAt >= :from
            group by year(p.paidAt), month(p.paidAt)
            """)
    List<Object[]> monthlyRevenue(@Param("from") LocalDateTime from);

    @Query("""
            select p.method, coalesce(sum(p.amount), 0) from Payment p
            where p.paidAt >= :from and p.paidAt < :to
            group by p.method
            """)
    List<Object[]> revenueByMethod(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
