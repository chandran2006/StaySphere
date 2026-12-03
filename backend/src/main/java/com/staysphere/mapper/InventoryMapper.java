package com.staysphere.mapper;

import com.staysphere.dto.InventoryDtos;
import com.staysphere.entity.Amenity;
import com.staysphere.entity.InventoryTransaction;

import java.math.BigDecimal;

public final class InventoryMapper {

    private InventoryMapper() {
    }

    public static InventoryDtos.AmenityResponse toResponse(Amenity a) {
        return new InventoryDtos.AmenityResponse(
                a.getId(),
                a.getAmenityName(),
                a.getUnit(),
                a.getStockQuantity(),
                a.getReorderLevel(),
                a.getUnitCost(),
                a.getStockQuantity().multiply(a.getUnitCost()),
                a.isLowStock(),
                a.isOutOfStock(),
                a.isActive(),
                a.getLastUpdated());
    }

    public static InventoryDtos.InventoryTxnResponse toResponse(InventoryTransaction t) {
        return new InventoryDtos.InventoryTxnResponse(
                t.getId(),
                t.getAmenity().getId(),
                t.getAmenity().getAmenityName(),
                t.getTxnType(),
                t.getQuantity(),
                t.getUnitCost() == null ? BigDecimal.ZERO : t.getUnitCost(),
                t.getBalanceAfter(),
                t.getReferenceType(),
                t.getReferenceId(),
                t.getNotes(),
                t.getCreatedBy(),
                t.getCreatedAt());
    }
}
