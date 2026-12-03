package com.staysphere.repository;

import com.staysphere.entity.Vendor;
import com.staysphere.enums.VendorStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VendorRepository extends JpaRepository<Vendor, Long>, JpaSpecificationExecutor<Vendor> {

    List<Vendor> findByStatusOrderByVendorName(VendorStatus status);

    boolean existsByVendorNameIgnoreCase(String vendorName);

    long countByStatus(VendorStatus status);

    @Query("""
            select v.vendorName, count(po), coalesce(sum(po.totalAmount), 0)
            from PurchaseOrder po join po.vendor v
            group by v.vendorName
            order by v.vendorName
            """)
    List<Object[]> purchaseTotalsByVendor();
}
