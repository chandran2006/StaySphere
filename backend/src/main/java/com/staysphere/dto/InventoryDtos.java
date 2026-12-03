package com.staysphere.dto;

import com.staysphere.enums.InventoryTxnType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record AmenityRequest(
            @NotBlank(message = "Amenity name is required") @Size(max = 80) String amenityName,
            @NotBlank(message = "Unit is required") @Size(max = 20) String unit,
            @NotNull @DecimalMin(value = "0.0", message = "Stock cannot be negative") BigDecimal stockQuantity,
            @NotNull @DecimalMin(value = "0.0", message = "Reorder level cannot be negative") BigDecimal reorderLevel,
            @NotNull @DecimalMin(value = "0.0", message = "Unit cost cannot be negative") BigDecimal unitCost) {
    }

    public record AmenityResponse(
            Long id,
            String amenityName,
            String unit,
            BigDecimal stockQuantity,
            BigDecimal reorderLevel,
            BigDecimal unitCost,
            BigDecimal stockValue,
            boolean lowStock,
            boolean outOfStock,
            boolean active,
            LocalDateTime lastUpdated) {
    }

    public record StockMovementRequest(
            @NotNull(message = "Amenity is required") Long amenityId,
            @NotNull(message = "Quantity is required")
            @DecimalMin(value = "0.01", message = "Quantity must be greater than zero") BigDecimal quantity,
            @DecimalMin(value = "0.0") BigDecimal unitCost,
            String referenceType,
            Long referenceId,
            @Size(max = 300) String notes) {
    }

    public record InventoryTxnResponse(
            Long id,
            Long amenityId,
            String amenityName,
            InventoryTxnType txnType,
            BigDecimal quantity,
            BigDecimal unitCost,
            BigDecimal balanceAfter,
            String referenceType,
            Long referenceId,
            String notes,
            String createdBy,
            LocalDateTime createdAt) {
    }
}
