package com.staysphere.repository;

import com.staysphere.entity.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, Long>,
        DocumentAnalyticsOperations {

    @Query(value = "{ 'bill.$id': ?0 }", sort = "{ 'paidAt': -1 }")
    List<Payment> findByBillIdOrderByPaidAtDesc(Long billId);

    @Query(value = "{ 'bill.$id': ?0, 'referenceNo': ?1 }", count = true)
    long countByBillIdAndReferenceNo(Long billId, String referenceNo);

    default boolean existsByBillIdAndReferenceNo(Long billId, String referenceNo) {
        return countByBillIdAndReferenceNo(billId, referenceNo) > 0;
    }

    @Query(value = "{ 'bill.$id': ?0, 'referenceNo': ?1 }", sort = "{ 'paidAt': -1 }")
    Optional<Payment> findFirstByBillIdAndReferenceNo(Long billId, String referenceNo);

    List<Payment> findTop8ByOrderByPaidAtDesc();

    List<Payment> findByPaidAtBetweenOrderByPaidAtAsc(LocalDateTime from, LocalDateTime to);
}
