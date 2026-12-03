package com.staysphere.repository;

import com.staysphere.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface InventoryTransactionRepository
        extends JpaRepository<InventoryTransaction, Long>, JpaSpecificationExecutor<InventoryTransaction> {

    List<InventoryTransaction> findTop100ByOrderByCreatedAtDesc();

    List<InventoryTransaction> findByAmenityIdOrderByCreatedAtDesc(Long amenityId);
}
