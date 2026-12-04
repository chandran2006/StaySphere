package com.staysphere.repository;

import com.staysphere.entity.Vendor;
import com.staysphere.enums.VendorStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface VendorRepository extends MongoRepository<Vendor, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations {

    List<Vendor> findByStatusOrderByVendorName(VendorStatus status);

    boolean existsByVendorNameIgnoreCase(String vendorName);

    long countByStatus(VendorStatus status);
}
