package com.staysphere.repository;

import com.staysphere.entity.InventoryTransaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface InventoryTransactionRepository extends MongoRepository<InventoryTransaction, Long>,
        DocumentSearchOperations {

    List<InventoryTransaction> findTop100ByOrderByCreatedAtDesc();

    @Query(value = "{ 'amenity.$id': ?0 }", sort = "{ 'createdAt': -1 }")
    List<InventoryTransaction> findByAmenityIdOrderByCreatedAtDesc(Long amenityId);
}
