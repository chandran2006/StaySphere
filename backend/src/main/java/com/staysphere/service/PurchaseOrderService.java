package com.staysphere.service;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.entity.*;
import com.staysphere.enums.PurchaseOrderStatus;
import com.staysphere.enums.VendorStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.PurchaseMapper;
import com.staysphere.repository.*;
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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Purchase order owner.
 *
 * <p>Stock is never increased before goods arrive: quantities are added to AMENITIES
 * only in {@link #receive}. Receiving is idempotent - re-posting the same delivery
 * quantities adds no extra stock and leaves the status unchanged.</p>
 */
@Service
@Profile("!demo")
@RequiredArgsConstructor
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final VendorRepository vendorRepository;
    private final AmenityRepository amenityRepository;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public Page<PurchaseDtos.PurchaseOrderResponse> search(PurchaseOrderStatus status, Long vendorId,
                                                           String query, Pageable pageable) {
        Specification<PurchaseOrder> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (vendorId != null) {
                predicates.add(cb.equal(root.get("vendor").get("id"), vendorId));
            }
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("poNumber")), term),
                        cb.like(cb.lower(root.get("vendor").get("vendorName")), term)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return purchaseOrderRepository.findAll(spec, pageable).map(PurchaseMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public PurchaseDtos.PurchaseOrderResponse get(Long id) {
        return PurchaseMapper.toResponse(require(id));
    }

    // ----------------------------------------------------------------- create

    @Transactional
    public PurchaseDtos.PurchaseOrderResponse create(PurchaseDtos.PurchaseOrderRequest request) {
        Vendor vendor = vendorRepository.findById(request.vendorId())
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found"));
        if (vendor.getStatus() != VendorStatus.ACTIVE) {
            throw new BusinessException("Cannot order from an inactive vendor");
        }
        if (request.expectedDeliveryDate() != null
                && request.expectedDeliveryDate().isBefore(LocalDate.now())) {
            throw new BusinessException("Expected delivery date cannot be in the past");
        }

        PurchaseOrder po = PurchaseOrder.builder()
                .poNumber(nextPoNumber())
                .vendor(vendor)
                .orderDate(LocalDate.now())
                .expectedDeliveryDate(request.expectedDeliveryDate())
                .status(request.submit() ? PurchaseOrderStatus.PENDING_APPROVAL : PurchaseOrderStatus.DRAFT)
                .createdBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .notes(request.notes())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseDtos.PurchaseLineRequest line : request.lines()) {
            Amenity amenity = amenityRepository.findById(line.amenityId())
                    .orElseThrow(() -> new ResourceNotFoundException("Amenity not found: " + line.amenityId()));
            BigDecimal lineTotal = line.quantity().multiply(line.unitPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            total = total.add(lineTotal);
            po.addLine(PurchaseOrderLine.builder()
                    .amenity(amenity)
                    .quantity(line.quantity())
                    .unitPrice(line.unitPrice())
                    .lineTotal(lineTotal)
                    .receivedQuantity(BigDecimal.ZERO)
                    .build());
        }
        po.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        purchaseOrderRepository.save(po);

        auditService.log("PURCHASE_ORDER_CREATED", "PURCHASE_ORDER", po.getId(),
                "Created " + po.getPoNumber() + " for " + vendor.getVendorName()
                        + " (" + po.getStatus() + ")");
        return PurchaseMapper.toResponse(po);
    }

    // ---------------------------------------------------------------- lifecycle

    @Transactional
    public PurchaseDtos.PurchaseOrderResponse submit(Long id) {
        PurchaseOrder po = require(id);
        if (po.getStatus() != PurchaseOrderStatus.DRAFT) {
            throw new BusinessException("Only draft orders can be submitted for approval");
        }
        po.setStatus(PurchaseOrderStatus.PENDING_APPROVAL);
        purchaseOrderRepository.save(po);
        auditService.log("PURCHASE_ORDER_SUBMITTED", "PURCHASE_ORDER", po.getId(),
                po.getPoNumber() + " submitted for approval");
        return PurchaseMapper.toResponse(po);
    }

    @Transactional
    public PurchaseDtos.PurchaseOrderResponse approve(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
        if (po.getStatus() == PurchaseOrderStatus.APPROVED) {
            return PurchaseMapper.toResponse(po);
        }
        if (po.getStatus() != PurchaseOrderStatus.PENDING_APPROVAL) {
            throw new BusinessException("Only orders pending approval can be approved");
        }
        po.setStatus(PurchaseOrderStatus.APPROVED);
        po.setApprovedBy(currentUser.idOrNull() == null ? null : currentUser.entity());
        po.setApprovedAt(LocalDateTime.now());
        purchaseOrderRepository.save(po);
        auditService.log("PURCHASE_ORDER_APPROVED", "PURCHASE_ORDER", po.getId(),
                po.getPoNumber() + " approved");
        return PurchaseMapper.toResponse(po);
    }

    @Transactional
    public PurchaseDtos.PurchaseOrderResponse markOrdered(Long id) {
        PurchaseOrder po = require(id);
        if (po.getStatus() != PurchaseOrderStatus.APPROVED) {
            throw new BusinessException("Only approved orders can be placed with the vendor");
        }
        po.setStatus(PurchaseOrderStatus.ORDERED);
        purchaseOrderRepository.save(po);
        auditService.log("PURCHASE_ORDER_PLACED", "PURCHASE_ORDER", po.getId(),
                po.getPoNumber() + " marked as ordered");
        return PurchaseMapper.toResponse(po);
    }

    @Transactional
    public PurchaseDtos.PurchaseOrderResponse cancel(Long id) {
        PurchaseOrder po = require(id);
        if (po.getStatus() == PurchaseOrderStatus.RECEIVED
                || po.getStatus() == PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BusinessException("Received orders cannot be cancelled; return the stock instead");
        }
        if (po.getStatus() == PurchaseOrderStatus.CANCELLED) {
            return PurchaseMapper.toResponse(po);
        }
        po.setStatus(PurchaseOrderStatus.CANCELLED);
        purchaseOrderRepository.save(po);
        auditService.log("PURCHASE_ORDER_CANCELLED", "PURCHASE_ORDER", po.getId(),
                po.getPoNumber() + " cancelled");
        return PurchaseMapper.toResponse(po);
    }

    /**
     * Receive goods. Only the delta between the requested cumulative received quantity
     * and the stored one is added to stock, so a repeated request is idempotent.
     */
    @Transactional
    public PurchaseDtos.PurchaseOrderResponse receive(Long id, PurchaseDtos.ReceiveRequest request) {
        PurchaseOrder po = purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
        if (!po.getStatus().isReceivable()) {
            throw new BusinessException("Order in status " + po.getStatus()
                    + " cannot receive stock. Approve or place the order first.");
        }

        Map<Long, PurchaseDtos.ReceiveLineRequest> byLine = new HashMap<>();
        request.lines().forEach(l -> byLine.put(l.lineId(), l));

        for (PurchaseOrderLine line : po.getLines()) {
            PurchaseDtos.ReceiveLineRequest update = byLine.get(line.getId());
            if (update == null) {
                continue;
            }
            BigDecimal newTotal = update.receivedQuantity().setScale(2, RoundingMode.HALF_UP);
            if (newTotal.compareTo(line.getQuantity()) > 0) {
                throw new BusinessException("Received quantity for " + line.getAmenity().getAmenityName()
                        + " exceeds ordered quantity " + line.getQuantity());
            }
            BigDecimal delta = newTotal.subtract(line.getReceivedQuantity());
            if (delta.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Received quantity cannot be reduced once posted");
            }
            if (delta.compareTo(BigDecimal.ZERO) > 0) {
                Amenity amenity = inventoryService.lockEntity(line.getAmenity().getId());
                inventoryService.applyReceipt(amenity, delta, line.getUnitPrice(),
                        "PURCHASE_ORDER", po.getId(),
                        "Received against " + po.getPoNumber()
                                + (request.notes() == null ? "" : " - " + request.notes()));
                line.setReceivedQuantity(newTotal);
            }
        }

        boolean allReceived = po.getLines().stream()
                .allMatch(l -> l.getReceivedQuantity().compareTo(l.getQuantity()) >= 0);
        boolean anyReceived = po.getLines().stream()
                .anyMatch(l -> l.getReceivedQuantity().compareTo(BigDecimal.ZERO) > 0);
        if (allReceived) {
            po.setStatus(PurchaseOrderStatus.RECEIVED);
            po.setReceivedAt(LocalDateTime.now());
        } else if (anyReceived) {
            po.setStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED);
        }
        purchaseOrderRepository.save(po);

        auditService.log("PURCHASE_ORDER_RECEIVED", "PURCHASE_ORDER", po.getId(),
                po.getPoNumber() + " receiving posted; status " + po.getStatus());
        return PurchaseMapper.toResponse(po);
    }

    private String nextPoNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String number = "PO-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM")) + "-"
                    + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
            if (!purchaseOrderRepository.existsByPoNumber(number)) {
                return number;
            }
        }
        throw new ConflictException("Could not allocate a purchase order number, please retry");
    }

    @Transactional(readOnly = true)
    public PurchaseOrder require(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
    }
}
