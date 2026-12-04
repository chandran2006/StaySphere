package com.staysphere.repository;

import com.staysphere.entity.Staff;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StaffRepository extends MongoRepository<Staff, Long>, DocumentSearchOperations {

    Optional<Staff> findByStaffCode(String staffCode);

    @Query("{ 'user.$id': ?0 }")
    Optional<Staff> findByUserId(Long userId);

    List<Staff> findByActiveTrueOrderByFirstNameAsc();

    List<Staff> findByDepartmentIgnoreCaseAndActiveTrueOrderByFirstNameAsc(String department);

    boolean existsByStaffCode(String staffCode);

    boolean existsByEmailIgnoreCase(String email);

    long countByActiveTrue();
}
