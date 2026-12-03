package com.staysphere.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class StaffDtos {

    private StaffDtos() {
    }

    public record StaffRequest(
            @NotBlank(message = "Staff code is required") @Size(max = 20) String staffCode,
            @NotBlank(message = "First name is required") @Size(max = 60) String firstName,
            @NotBlank(message = "Last name is required") @Size(max = 60) String lastName,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[0-9+\\- ]{7,20}$", message = "Enter a valid phone number") String phone,
            @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Designation is required") String designation,
            @NotBlank(message = "Department is required") String department,
            String shift,
            LocalDate joinedOn,
            Boolean active,
            Long userId) {
    }

    public record StaffResponse(
            Long id,
            String staffCode,
            String firstName,
            String lastName,
            String fullName,
            String phone,
            String email,
            String designation,
            String department,
            String shift,
            LocalDate joinedOn,
            boolean active,
            Long userId) {
    }
}
