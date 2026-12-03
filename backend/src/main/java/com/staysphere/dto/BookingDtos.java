package com.staysphere.dto;

import com.staysphere.enums.BookingStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record BookingRequest(
            @NotNull(message = "Guest is required") Long guestId,
            @NotNull(message = "Room is required") Long roomId,
            @NotNull(message = "Check-in date is required") LocalDate checkInDate,
            @NotNull(message = "Check-out date is required") LocalDate checkOutDate,
            @NotNull @Min(value = 1, message = "At least one adult is required")
            @Max(value = 10, message = "Too many adults for one room") Integer adults,
            @Min(value = 0, message = "Children cannot be negative") Integer children,
            @Size(max = 500) String specialRequests) {
    }

    public record BookingModifyRequest(
            Long guestId,
            Long roomId,
            @NotNull(message = "Check-in date is required") LocalDate checkInDate,
            @NotNull(message = "Check-out date is required") LocalDate checkOutDate,
            @NotNull @Min(1) Integer adults,
            @Min(0) Integer children,
            @Size(max = 500) String specialRequests) {
    }

    public record CancelRequest(@Size(max = 300) String reason) {
    }

    public record BookingResponse(
            Long id,
            String bookingRef,
            Long guestId,
            String guestName,
            String guestPhone,
            Long roomId,
            String roomNumber,
            String roomType,
            LocalDate bookingDate,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            Integer adults,
            Integer children,
            BookingStatus status,
            BigDecimal nightlyTariff,
            Integer nights,
            BigDecimal totalAmount,
            String seasonCode,
            String specialRequests,
            boolean checkedIn,
            boolean billed,
            LocalDateTime createdAt) {
    }

    public record TariffQuote(
            Long roomId,
            String roomType,
            BigDecimal baseTariff,
            String seasonCode,
            String seasonName,
            BigDecimal multiplier,
            BigDecimal nightlyTariff,
            int nights,
            BigDecimal totalAmount) {
    }
}
