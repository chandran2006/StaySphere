package com.staysphere.dto;

import com.staysphere.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password) {
    }

    public record RefreshRequest(
            @NotBlank(message = "Refresh token is required") String refreshToken) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Username is required")
            @Size(min = 4, max = 50, message = "Username must be 4-50 characters") String username,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String password,
            @NotBlank(message = "Full name is required") String fullName,
            String phone,
            @NotNull(message = "Role is required") Role role) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 72, message = "Password must be at least 8 characters") String newPassword) {
    }

    public record UserResponse(
            Long id,
            String username,
            String email,
            String fullName,
            String phone,
            boolean active,
            List<String> roles,
            LocalDateTime lastLoginAt,
            LocalDateTime createdAt) {
    }

    public record AuthResponse(
            String token,
            String refreshToken,
            String tokenType,
            long expiresInMs,
            UserResponse user) {
    }

    public record StatusUpdateRequest(boolean active) {
    }

    public record MessageResponse(String message) {
    }
}
