package com.staysphere.dto;

import com.staysphere.enums.IdProofType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class GuestDtos {

    private GuestDtos() {
    }

    public record GuestRequest(
            @NotBlank(message = "First name is required") @Size(max = 60) String firstName,
            @NotBlank(message = "Last name is required") @Size(max = 60) String lastName,
            @NotBlank(message = "Email is required") @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number") String phone,
            @Size(max = 300) String address,
            IdProofType idProofType,
            @Size(max = 40) String idProofNumber) {
    }

    public record GuestResponse(
            Long id,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            String address,
            IdProofType idProofType,
            String idProofNumber,
            boolean active,
            LocalDateTime createdAt) {
    }

    public record GuestDetailResponse(
            GuestResponse guest,
            long totalStays,
            long activeBookings,
            BigDecimal totalSpending) {
    }
}
