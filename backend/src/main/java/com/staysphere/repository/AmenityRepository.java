package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AmenityRepository extends JpaRepository<Amenity, Long>, JpaSpecificationExecutor<Amenity> {

    Optional<Amenity> findByAmenityNameIgnoreCase(String amenityName);

    boolean existsByAmenityNameIgnoreCase(String amenityName);

    long countByActiveTrue();

    /** Row lock so concurrent stock movements cannot both read the same balance. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Amenity a where a.id = :id")
    Optional<Amenity> findByIdForUpdate(@Param("id") Long id);

    @Query("select a from Amenity a where a.active = true and a.stockQuantity <= a.reorderLevel order by a.amenityName")
    List<Amenity> findLowStock();

    @Query("select a from Amenity a where a.stockQuantity = 0 order by a.amenityName")
    List<Amenity> findOutOfStock();

    @Query("select coalesce(sum(a.stockQuantity * a.unitCost), 0) from Amenity a")
    BigDecimal totalStockValue();

    @Query("select count(a) from Amenity a where a.stockQuantity <= a.reorderLevel")
    long countLowStock();

    @Query("select count(a) from Amenity a where a.stockQuantity = 0")
    long countOutOfStock();
}
