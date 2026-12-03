package com.staysphere.service;

import com.staysphere.dto.StaffDtos;
import com.staysphere.entity.Staff;
import com.staysphere.entity.User;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.StaffMapper;
import com.staysphere.repository.StaffRepository;
import com.staysphere.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class StaffService {

    private final StaffRepository staffRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<StaffDtos.StaffResponse> search(String query, String department, Boolean active, Pageable pageable) {
        Specification<Staff> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), term),
                        cb.like(cb.lower(root.get("lastName")), term),
                        cb.like(cb.lower(root.get("staffCode")), term),
                        cb.like(cb.lower(root.get("designation")), term)));
            }
            if (department != null && !department.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("department")), department.toLowerCase()));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return staffRepository.findAll(spec, pageable).map(StaffMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<StaffDtos.StaffResponse> active() {
        return staffRepository.findByActiveTrueOrderByFirstNameAsc()
                .stream().map(StaffMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StaffDtos.StaffResponse get(Long id) {
        return StaffMapper.toResponse(require(id));
    }

    @Transactional
    public StaffDtos.StaffResponse create(StaffDtos.StaffRequest request) {
        String code = request.staffCode().trim().toUpperCase();
        if (staffRepository.existsByStaffCode(code)) {
            throw new ConflictException("Staff code already exists: " + code);
        }
        if (request.email() != null && !request.email().isBlank()
                && staffRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("A staff member with this email already exists");
        }
        Staff staff = Staff.builder()
                .staffCode(code)
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone().trim())
                .email(request.email())
                .designation(request.designation())
                .department(request.department())
                .shift(request.shift())
                .joinedOn(request.joinedOn() == null ? LocalDate.now() : request.joinedOn())
                .active(request.active() == null || request.active())
                .user(resolveUser(request.userId()))
                .build();
        staffRepository.save(staff);
        auditService.log("STAFF_CREATED", "STAFF", staff.getId(), "Created staff " + staff.getFullName());
        return StaffMapper.toResponse(staff);
    }

    @Transactional
    public StaffDtos.StaffResponse update(Long id, StaffDtos.StaffRequest request) {
        Staff staff = require(id);
        String code = request.staffCode().trim().toUpperCase();
        staffRepository.findByStaffCode(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Another staff member uses code " + code);
            }
        });
        staff.setStaffCode(code);
        staff.setFirstName(request.firstName().trim());
        staff.setLastName(request.lastName().trim());
        staff.setPhone(request.phone().trim());
        staff.setEmail(request.email());
        staff.setDesignation(request.designation());
        staff.setDepartment(request.department());
        staff.setShift(request.shift());
        if (request.joinedOn() != null) {
            staff.setJoinedOn(request.joinedOn());
        }
        if (request.active() != null) {
            staff.setActive(request.active());
        }
        staff.setUser(resolveUser(request.userId()));
        staffRepository.save(staff);
        auditService.log("STAFF_UPDATED", "STAFF", staff.getId(), "Updated staff " + staff.getFullName());
        return StaffMapper.toResponse(staff);
    }

    private User resolveUser(Long userId) {
        if (userId == null) {
            return null;
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found: " + userId));
    }

    @Transactional(readOnly = true)
    public Staff require(Long id) {
        return staffRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found: " + id));
    }
}
