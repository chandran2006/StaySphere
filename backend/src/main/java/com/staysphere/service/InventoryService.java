package com.staysphere.service;

import com.staysphere.dto.InventoryDtos;
import com.staysphere.entity.Amenity;
import com.staysphere.entity.InventoryTransaction;
import com.staysphere.enums.InventoryTxnType;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.InventoryMapper;
import com.staysphere.repository.AmenityRepository;
import com.staysphere.repository.InventoryTransactionRepository;
import com.staysphere.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class InventoryService {

    private final AmenityRepository amenityRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<InventoryDtos.AmenityResponse> search(String query, Boolean lowStock, Boolean active, Pageable pageable) {
        Specification<Amenity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("amenityName")),
                        "%" + query.trim().toLowerCase() + "%"));
            }
            if (Boolean.TRUE.equals(lowStock)) {
                predicates.add(cb.lessThanOrEqualTo(root.get("stockQuantity"), root.get("reorderLevel")));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return amenityRepository.findAll(spec, pageable).map(InventoryMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public InventoryDtos.AmenityResponse get(Long id) {
        return InventoryMapper.toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public List<InventoryDtos.AmenityResponse> lowStock() {
        return amenityRepository.findLowStock().stream().map(InventoryMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BigDecimal totalStockValue() {
        return amenityRepository.totalStockValue();
    }

    @Transactional
    public InventoryDtos.AmenityResponse create(InventoryDtos.AmenityRequest request) {
        String name = request.amenityName().trim();
        if (amenityRepository.existsByAmenityNameIgnoreCase(name)) {
            throw new ConflictException("An amenity with this name already exists");
        }
        Amenity amenity = Amenity.builder()
                .amenityName(name)
                .unit(request.unit().trim())
                .stockQuantity(request.stockQuantity())
                .reorderLevel(request.reorderLevel())
                .unitCost(request.unitCost())
                .active(true)
                .lastUpdated(LocalDateTime.now())
                .build();
        amenityRepository.save(amenity);
        if (amenity.getStockQuantity().compareTo(BigDecimal.ZERO) > 0) {
            recordTransaction(amenity, InventoryTxnType.STOCK_IN, amenity.getStockQuantity(),
                    amenity.getUnitCost(), "AMENITY", amenity.getId(), "Opening stock");
        }
        auditService.log("AMENITY_CREATED", "AMENITY", amenity.getId(), "Created amenity " + name);
        return InventoryMapper.toResponse(amenity);
    }

    @Transactional
    public InventoryDtos.AmenityResponse update(Long id, InventoryDtos.AmenityRequest request) {
        Amenity amenity = require(id);
        String name = request.amenityName().trim();
        amenityRepository.findByAmenityNameIgnoreCase(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Another amenity already uses this name");
            }
        });
        // Stock is changed only through stock-in/out so every movement stays auditable.
        amenity.setAmenityName(name);
        amenity.setUnit(request.unit().trim());
        amenity.setReorderLevel(request.reorderLevel());
        amenity.setUnitCost(request.unitCost());
        amenity.setLastUpdated(LocalDateTime.now());
        amenityRepository.save(amenity);
        auditService.log("AMENITY_UPDATED", "AMENITY", amenity.getId(), "Updated amenity " + name);
        return InventoryMapper.toResponse(amenity);
    }

    @Transactional
    public InventoryDtos.AmenityResponse stockIn(InventoryDtos.StockMovementRequest request) {
        Amenity amenity = lock(request.amenityId());
        BigDecimal qty = request.quantity();
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Quantity must be greater than zero");
        }
        amenity.setStockQuantity(amenity.getStockQuantity().add(qty));
        if (request.unitCost() != null && request.unitCost().compareTo(BigDecimal.ZERO) > 0) {
            amenity.setUnitCost(request.unitCost());
        }
        amenity.setLastUpdated(LocalDateTime.now());
        amenityRepository.save(amenity);
        recordTransaction(amenity, InventoryTxnType.STOCK_IN, qty, request.unitCost(),
                request.referenceType() == null ? "MANUAL" : request.referenceType(),
                request.referenceId(), request.notes());
        auditService.log("STOCK_IN", "AMENITY", amenity.getId(),
                "Received " + qty + " " + amenity.getUnit() + " of " + amenity.getAmenityName());
        return InventoryMapper.toResponse(amenity);
    }

    @Transactional
    public InventoryDtos.AmenityResponse stockOut(InventoryDtos.StockMovementRequest request) {
        Amenity amenity = lock(request.amenityId());
        BigDecimal qty = request.quantity();
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Quantity must be greater than zero");
        }
        if (amenity.getStockQuantity().compareTo(qty) < 0) {
            throw new BusinessException("Insufficient stock: only " + amenity.getStockQuantity()
                    + " " + amenity.getUnit() + " available");
        }
        amenity.setStockQuantity(amenity.getStockQuantity().subtract(qty));
        amenity.setLastUpdated(LocalDateTime.now());
        amenityRepository.save(amenity);
        recordTransaction(amenity, InventoryTxnType.STOCK_OUT, qty, amenity.getUnitCost(),
                request.referenceType() == null ? "MANUAL" : request.referenceType(),
                request.referenceId(), request.notes());
        auditService.log("STOCK_OUT", "AMENITY", amenity.getId(),
                "Issued " + qty + " " + amenity.getUnit() + " of " + amenity.getAmenityName());
        return InventoryMapper.toResponse(amenity);
    }

    /** Used by purchase-order receiving inside its own transaction. */
    @Transactional
    public void applyReceipt(Amenity amenity, BigDecimal qty, BigDecimal unitCost,
                             String referenceType, Long referenceId, String notes) {
        amenity.setStockQuantity(amenity.getStockQuantity().add(qty));
        if (unitCost != null && unitCost.compareTo(BigDecimal.ZERO) > 0) {
            amenity.setUnitCost(unitCost);
        }
        amenity.setLastUpdated(LocalDateTime.now());
        amenityRepository.save(amenity);
        recordTransaction(amenity, InventoryTxnType.PO_RECEIPT, qty, unitCost, referenceType, referenceId, notes);
    }

    private void recordTransaction(Amenity amenity, InventoryTxnType type, BigDecimal qty,
                                   BigDecimal unitCost, String refType, Long refId, String notes) {
        transactionRepository.save(InventoryTransaction.builder()
                .amenity(amenity)
                .txnType(type)
                .quantity(qty)
                .unitCost(unitCost)
                .balanceAfter(amenity.getStockQuantity())
                .referenceType(refType)
                .referenceId(refId)
                .notes(notes)
                .createdBy(currentUser.username())
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Transactional(readOnly = true)
    public Page<InventoryDtos.InventoryTxnResponse> transactions(Long amenityId, Pageable pageable) {
        Page<InventoryTransaction> page = amenityId == null
                ? transactionRepository.findAll(pageable)
                : transactionRepository.findAll((root, cq, cb) ->
                        cb.equal(root.get("amenity").get("id"), amenityId), pageable);
        return page.map(InventoryMapper::toResponse);
    }

    private Amenity lock(Long id) {
        return amenityRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not found: " + id));
    }

    @Transactional(readOnly = true)
    public Amenity require(Long id) {
        return amenityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not found: " + id));
    }

    @Transactional(readOnly = true)
    public Amenity lockEntity(Long id) {
        return amenityRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not found: " + id));
    }
}
