package com.staysphere.repository;

import com.staysphere.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Long>, JpaSpecificationExecutor<Staff> {
    Optional<Staff> findByStaffCode(String staffCode);
    Optional<Staff> findByUserId(Long userId);
    List<Staff> findByActiveTrueOrderByFirstNameAsc();
    List<Staff> findByDepartmentIgnoreCaseAndActiveTrueOrderByFirstNameAsc(String department);
    boolean existsByStaffCode(String staffCode);
    boolean existsByEmailIgnoreCase(String email);
    long countByActiveTrue();
}
