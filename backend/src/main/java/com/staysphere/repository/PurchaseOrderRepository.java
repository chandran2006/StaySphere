package com.staysphere.repository;

import com.staysphere.entity.PurchaseOrder;
import com.staysphere.enums.PurchaseOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository
        extends JpaRepository<PurchaseOrder, Long>, JpaSpecificationExecutor<PurchaseOrder> {

    Optional<PurchaseOrder> findByPoNumber(String poNumber);

    /** Serialises receiving so a repeated delivery post cannot double-increase stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select po from PurchaseOrder po where po.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);

    boolean existsByPoNumber(String poNumber);

    long countByStatus(PurchaseOrderStatus status);

    List<PurchaseOrder> findByStatusInOrderByOrderDateDesc(List<PurchaseOrderStatus> statuses);

    List<PurchaseOrder> findByVendorIdOrderByOrderDateDesc(Long vendorId);
}
