package com.staysphere.dto;

import com.staysphere.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {
    }

    /** Shared password policy: at least 8 characters with upper case, lower case and a digit. */
    public static final String PASSWORD_PATTERN = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MESSAGE =
            "Use at least 8 characters including upper case, lower case and a number";
    public static final String USERNAME_PATTERN = "^[A-Za-z0-9._-]{4,50}$";
    public static final String PHONE_PATTERN = "^[0-9+()\\-\\s]{7,20}$";

    public record LoginRequest(
            @NotBlank(message = "Username or email is required") String username,
            @NotBlank(message = "Password is required") String password) {
    }

    public record RefreshRequest(
            @NotBlank(message = "Refresh token is required") String refreshToken) {
    }

    /** Account created by an administrator: active immediately. */
    public record RegisterRequest(
            @NotBlank(message = "Username is required")
            @Pattern(regexp = USERNAME_PATTERN, message = "Use 4-50 letters, digits, dots, dashes or underscores")
            String username,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Password is required")
            @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE) String password,
            @NotBlank(message = "Full name is required") String fullName,
            @Pattern(regexp = PHONE_PATTERN, message = "Enter a valid phone number")
            String phone,
            @NotNull(message = "Role is required") Role role) {
    }

    /**
     * Public staff self-registration. The account is stored as PENDING and the
     * requested role is limited to the operational roles (never ADMIN).
     */
    public record SignupRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be 2-120 characters") String fullName,
            @NotBlank(message = "Username is required")
            @Pattern(regexp = USERNAME_PATTERN, message = "Use 4-50 letters, digits, dots, dashes or underscores")
            String username,
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email") String email,
            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = PHONE_PATTERN, message = "Enter a valid phone number") String phone,
            @NotBlank(message = "Password is required")
            @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE) String password,
            @NotBlank(message = "Confirm your password") String confirmPassword,
            @NotNull(message = "Select the role you are applying for") Role requestedRole) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required") String currentPassword,
            @NotBlank(message = "New password is required")
            @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email") String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required") String token,
            @NotBlank(message = "New password is required")
            @Pattern(regexp = PASSWORD_PATTERN, message = PASSWORD_MESSAGE) String newPassword,
            @NotBlank(message = "Confirm your password") String confirmPassword) {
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
            LocalDateTime createdAt,
            String accountStatus) {
    }

    public record AuthResponse(
            String token,
            String refreshToken,
            String tokenType,
            long expiresInMs,
            UserResponse user) {
    }

    /** {@code resetToken} is only filled in when the development flag is enabled. */
    public record PasswordResetResponse(String message, String resetToken) {
    }

    public record TokenValidityResponse(boolean valid) {
    }

    public record RoleUpdateRequest(@NotNull(message = "Role is required") Role role) {
    }

    public record StatusUpdateRequest(boolean active) {
    }

    public record MessageResponse(String message) {
    }
}
