package com.staysphere.repository;

import com.staysphere.entity.Guest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface GuestRepository extends MongoRepository<Guest, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations {

    Optional<Guest> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByIdProofNumber(String idProofNumber);

    long countByActiveTrue();
}
