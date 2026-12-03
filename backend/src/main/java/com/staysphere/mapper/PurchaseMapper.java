package com.staysphere.mapper;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.entity.PurchaseOrder;
import com.staysphere.entity.PurchaseOrderLine;

public final class PurchaseMapper {

    private PurchaseMapper() {
    }

    public static PurchaseDtos.PurchaseLineResponse toResponse(PurchaseOrderLine l) {
        return new PurchaseDtos.PurchaseLineResponse(
                l.getId(),
                l.getAmenity().getId(),
                l.getAmenity().getAmenityName(),
                l.getAmenity().getUnit(),
                l.getQuantity(),
                l.getUnitPrice(),
                l.getLineTotal(),
                l.getReceivedQuantity(),
                l.getQuantity().subtract(l.getReceivedQuantity()));
    }

    public static PurchaseDtos.PurchaseOrderResponse toResponse(PurchaseOrder po) {
        return new PurchaseDtos.PurchaseOrderResponse(
                po.getId(),
                po.getPoNumber(),
                po.getVendor().getId(),
                po.getVendor().getVendorName(),
                po.getOrderDate(),
                po.getExpectedDeliveryDate(),
                po.getStatus(),
                po.getTotalAmount(),
                po.getCreatedBy() == null ? null : po.getCreatedBy().getFullName(),
                po.getApprovedBy() == null ? null : po.getApprovedBy().getFullName(),
                po.getApprovedAt(),
                po.getReceivedAt(),
                po.getNotes(),
                po.getLines().stream().map(PurchaseMapper::toResponse).toList(),
                po.getCreatedAt());
    }
}
