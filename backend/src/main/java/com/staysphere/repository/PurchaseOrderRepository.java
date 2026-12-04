package com.staysphere.repository;

import com.staysphere.entity.PurchaseOrder;
import com.staysphere.enums.PurchaseOrderStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends MongoRepository<PurchaseOrder, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations, DocumentLockOperations {

    Optional<PurchaseOrder> findByPoNumber(String poNumber);

    boolean existsByPoNumber(String poNumber);

    long countByStatus(PurchaseOrderStatus status);

    List<PurchaseOrder> findByStatusInOrderByOrderDateDesc(List<PurchaseOrderStatus> statuses);

    @Query(value = "{ 'vendor.$id': ?0 }", sort = "{ 'orderDate': -1 }")
    List<PurchaseOrder> findByVendorIdOrderByOrderDateDesc(Long vendorId);
}
