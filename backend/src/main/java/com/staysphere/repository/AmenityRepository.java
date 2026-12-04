package com.staysphere.repository;

import com.staysphere.entity.Amenity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface AmenityRepository extends MongoRepository<Amenity, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations {

    Optional<Amenity> findByAmenityNameIgnoreCase(String amenityName);

    boolean existsByAmenityNameIgnoreCase(String amenityName);

    long countByActiveTrue();
}
