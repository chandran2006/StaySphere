package com.staysphere.dto;

import com.staysphere.enums.PurchaseOrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class PurchaseDtos {

    private PurchaseDtos() {
    }

    public record PurchaseLineRequest(
            @NotNull(message = "Amenity is required") Long amenityId,
            @NotNull(message = "Quantity is required") @DecimalMin(value = "0.01", message = "Quantity must be positive") BigDecimal quantity,
            @NotNull(message = "Unit price is required") @DecimalMin(value = "0.0", message = "Unit price cannot be negative") BigDecimal unitPrice) {
    }

    public record PurchaseOrderRequest(
            @NotNull(message = "Vendor is required") Long vendorId,
            LocalDate expectedDeliveryDate,
            @Size(max = 400) String notes,
            boolean submit,
            @NotEmpty(message = "At least one line item is required")
            @Valid List<PurchaseLineRequest> lines) {
    }

    public record ReceiveLineRequest(
            @NotNull(message = "Line is required") Long lineId,
            @NotNull(message = "Received quantity is required")
            @Min(value = 0, message = "Received quantity cannot be negative") BigDecimal receivedQuantity) {
    }

    public record ReceiveRequest(
            @NotEmpty(message = "At least one line is required")
            @Valid List<ReceiveLineRequest> lines,
            @Size(max = 300) String notes) {
    }

    public record PurchaseLineResponse(
            Long id,
            Long amenityId,
            String amenityName,
            String unit,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal,
            BigDecimal receivedQuantity,
            BigDecimal pendingQuantity) {
    }

    public record PurchaseOrderResponse(
            Long id,
            String poNumber,
            Long vendorId,
            String vendorName,
            LocalDate orderDate,
            LocalDate expectedDeliveryDate,
            PurchaseOrderStatus status,
            BigDecimal totalAmount,
            String createdBy,
            String approvedBy,
            LocalDateTime approvedAt,
            LocalDateTime receivedAt,
            String notes,
            List<PurchaseLineResponse> lines,
            LocalDateTime createdAt) {
    }
}
