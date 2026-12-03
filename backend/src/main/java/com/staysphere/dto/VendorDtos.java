package com.staysphere.dto;

import com.staysphere.enums.VendorStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class VendorDtos {

    private VendorDtos() {
    }

    public record VendorRequest(
            @NotBlank(message = "Vendor name is required") @Size(max = 120) String vendorName,
            @NotBlank(message = "Contact person is required") @Size(max = 100) String contactPerson,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number") String phone,
            @Email(message = "Enter a valid email") String email,
            @Size(max = 300) String address,
            VendorStatus status) {
    }

    public record VendorResponse(
            Long id,
            String vendorName,
            String contactPerson,
            String phone,
            String email,
            String address,
            VendorStatus status,
            LocalDateTime createdAt) {
    }

    public record VendorStatusRequest(VendorStatus status) {
    }
}
