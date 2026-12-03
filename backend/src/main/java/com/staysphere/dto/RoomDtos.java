package com.staysphere.dto;

import com.staysphere.enums.RoomStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class RoomDtos {

    private RoomDtos() {
    }

    public record RoomTypeResponse(
            Long id,
            String typeName,
            String description,
            BigDecimal baseTariff,
            Integer maxCapacity,
            String amenities,
            long roomCount) {
    }

    public record RoomRequest(
            @NotBlank(message = "Room number is required") @Size(max = 10) String roomNumber,
            @NotNull(message = "Room type is required") Long roomTypeId,
            @NotNull(message = "Floor is required") @Min(value = 0, message = "Floor cannot be negative") Integer floorNumber,
            @NotNull(message = "Maximum capacity is required") @Min(1) Integer maxCapacity,
            @NotNull(message = "Tariff is required") @DecimalMin(value = "0.0", inclusive = false) BigDecimal tariff,
            RoomStatus status,
            @Size(max = 300) String notes) {
    }

    public record RoomStatusRequest(@NotNull(message = "Status is required") RoomStatus status) {
    }

    public record RoomResponse(
            Long id,
            String roomNumber,
            Long roomTypeId,
            String roomType,
            Integer floorNumber,
            Integer maxCapacity,
            BigDecimal tariff,
            RoomStatus status,
            String notes) {
    }

    public record AvailabilityResponse(
            LocalDate checkIn,
            LocalDate checkOut,
            long totalAvailable,
            List<RoomResponse> rooms) {
    }

    public record RoomSummary(
            long total,
            Map<String, Long> byStatus,
            List<RoomTypeResponse> roomTypes) {
    }
}
