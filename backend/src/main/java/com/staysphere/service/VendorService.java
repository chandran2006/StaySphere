package com.staysphere.service;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.dto.VendorDtos;
import com.staysphere.entity.Vendor;
import com.staysphere.enums.VendorStatus;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.PurchaseMapper;
import com.staysphere.mapper.VendorMapper;
import com.staysphere.repository.PurchaseOrderRepository;
import com.staysphere.repository.VendorRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class VendorService {

    private final VendorRepository vendorRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<VendorDtos.VendorResponse> search(String query, VendorStatus status, Pageable pageable) {
        Specification<Vendor> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("vendorName")), term),
                        cb.like(cb.lower(root.get("contactPerson")), term),
                        cb.like(cb.lower(root.get("email")), term),
                        cb.like(root.get("phone"), term)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return vendorRepository.findAll(spec, pageable).map(VendorMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<VendorDtos.VendorResponse> activeVendors() {
        return vendorRepository.findByStatusOrderByVendorName(VendorStatus.ACTIVE)
                .stream().map(VendorMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public VendorDtos.VendorResponse get(Long id) {
        return VendorMapper.toResponse(require(id));
    }

    @Transactional
    public VendorDtos.VendorResponse create(VendorDtos.VendorRequest request) {
        String name = request.vendorName().trim();
        if (vendorRepository.existsByVendorNameIgnoreCase(name)) {
            throw new ConflictException("A vendor with this name already exists");
        }
        Vendor vendor = Vendor.builder()
                .vendorName(name)
                .contactPerson(request.contactPerson().trim())
                .phone(request.phone().trim())
                .email(request.email())
                .address(request.address())
                .status(request.status() == null ? VendorStatus.ACTIVE : request.status())
                .build();
        vendorRepository.save(vendor);
        auditService.log("VENDOR_CREATED", "VENDOR", vendor.getId(), "Created vendor " + name);
        return VendorMapper.toResponse(vendor);
    }

    @Transactional
    public VendorDtos.VendorResponse update(Long id, VendorDtos.VendorRequest request) {
        Vendor vendor = require(id);
        String name = request.vendorName().trim();
        vendorRepository.findAll().stream()
                .filter(v -> v.getVendorName().equalsIgnoreCase(name) && !v.getId().equals(id))
                .findFirst()
                .ifPresent(v -> {
                    throw new ConflictException("Another vendor already uses this name");
                });
        vendor.setVendorName(name);
        vendor.setContactPerson(request.contactPerson().trim());
        vendor.setPhone(request.phone().trim());
        vendor.setEmail(request.email());
        vendor.setAddress(request.address());
        if (request.status() != null) {
            vendor.setStatus(request.status());
        }
        vendorRepository.save(vendor);
        auditService.log("VENDOR_UPDATED", "VENDOR", vendor.getId(), "Updated vendor " + name);
        return VendorMapper.toResponse(vendor);
    }

    @Transactional
    public VendorDtos.VendorResponse setStatus(Long id, VendorStatus status) {
        Vendor vendor = require(id);
        vendor.setStatus(status);
        vendorRepository.save(vendor);
        auditService.log("VENDOR_STATUS_CHANGED", "VENDOR", vendor.getId(),
                "Vendor " + vendor.getVendorName() + " set to " + status);
        return VendorMapper.toResponse(vendor);
    }

    @Transactional(readOnly = true)
    public List<PurchaseDtos.PurchaseOrderResponse> purchaseHistory(Long id) {
        require(id);
        return purchaseOrderRepository.findByVendorIdOrderByOrderDateDesc(id).stream()
                .map(PurchaseMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Vendor require(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found: " + id));
    }
}
