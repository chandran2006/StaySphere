package com.staysphere.service;

import com.staysphere.dto.AuthDtos;
import com.staysphere.entity.PasswordResetToken;
import com.staysphere.entity.RoleEntity;
import com.staysphere.entity.User;
import com.staysphere.enums.AccountStatus;
import com.staysphere.enums.Role;
import com.staysphere.exception.AccountStatusException;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.UserMapper;
import com.staysphere.repository.PasswordResetTokenRepository;
import com.staysphere.repository.RoleRepository;
import com.staysphere.repository.UserRepository;
import com.staysphere.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@Profile("!demo")
public class AuthService {

    /** Reset links stay valid for 30 minutes and can be used once. */
    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);

    /** Roles the public signup form may request. Administrator is never self-assigned. */
    private static final List<Role> SELF_SERVICE_ROLES =
            List.of(Role.RECEPTION, Role.HOUSEKEEPING, Role.PURCHASE);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;
    private final LoginAttemptService loginAttempts;
    private final boolean resetTokenInResponse;

    protected AuthService(UserRepository ur,
                          RoleRepository rr,
                          PasswordResetTokenRepository rtr,
                          PasswordEncoder pe,
                          AuthenticationManager am,
                          UserDetailsService uds,
                          JwtUtil jwt,
                          AuditService audit,
                          LoginAttemptService attempts,
                          @Value("${staysphere.auth.reset-token-in-response:false}")
                          boolean resetTokenInResponse) {
        this.userRepository = ur;
        this.roleRepository = rr;
        this.resetTokenRepository = rtr;
        this.passwordEncoder = pe;
        this.authenticationManager = am;
        this.userDetailsService = uds;
        this.jwtUtil = jwt;
        this.auditService = audit;
        this.loginAttempts = attempts;
        this.resetTokenInResponse = resetTokenInResponse;
    }

    // -------------------------------------------------------------- sign-in

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.username() == null ? "" : request.username().trim();
        loginAttempts.assertAllowed(identifier);

        User user = findByIdentifier(identifier)
                .orElseThrow(() -> {
                    loginAttempts.recordFailure(identifier);
                    return new BadCredentialsException("Invalid username or password");
                });

        AccountStatus status = user.effectiveStatus();
        if (status != AccountStatus.ACTIVE) {
            throw new AccountStatusException(switch (status) {
                case PENDING -> "Your registration is awaiting administrator approval.";
                case REJECTED -> "Your registration request was rejected. Please contact the administrator.";
                case DISABLED -> "This account is deactivated. Please contact the administrator.";
                case ACTIVE -> "";
            });
        }

        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    user.getUsername(), request.password()));
        } catch (AuthenticationException ex) {
            loginAttempts.recordFailure(identifier);
            throw new BadCredentialsException("Invalid username or password");
        }
        loginAttempts.clear(identifier);

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        AuthDtos.AuthResponse response = issueTokens(user);
        auditService.log("LOGIN", "USER", user.getId(),
                "Successful login for " + user.getUsername());
        return response;
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String username;
        String stamp;
        try {
            if (!JwtUtil.TYPE_REFRESH.equals(jwtUtil.extractTokenType(request.refreshToken()))) {
                throw new BusinessException("A refresh token is required");
            }
            username = jwtUtil.extractUsername(request.refreshToken());
            stamp = jwtUtil.extractPasswordStamp(request.refreshToken());
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (user.effectiveStatus() != AccountStatus.ACTIVE) {
            throw new AccountStatusException("This account is not active. Please contact the administrator.");
        }
        // A password change/reset invalidates refresh tokens issued before it.
        if (stamp != null && !stamp.equals(JwtUtil.passwordStamp(user.getPasswordHash()))) {
            throw new BadCredentialsException("Your password changed. Please sign in again.");
        }
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse me(String username) {
        return UserMapper.toResponse(userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found")));
    }

    public void logout(String username) {
        auditService.log("LOGOUT", "USER", null, "User " + username + " logged out");
    }

    private AuthDtos.AuthResponse issueTokens(User user) {
        UserDetails details = userDetailsService.loadUserByUsername(user.getUsername());
        String access = jwtUtil.generateAccessToken(details);
        String refresh = jwtUtil.generateRefreshToken(details,
                JwtUtil.passwordStamp(user.getPasswordHash()));
        return new AuthDtos.AuthResponse(access, refresh, "Bearer",
                jwtUtil.getExpirationMs(), UserMapper.toResponse(user));
    }

    private java.util.Optional<User> findByIdentifier(String identifier) {
        return userRepository.findByUsernameIgnoreCase(identifier)
                .or(() -> userRepository.findByEmailIgnoreCase(identifier));
    }

    // ------------------------------------------------------- registration

    /**
     * Public staff registration. The account is created PENDING and cannot sign in
     * until an administrator approves it; only operational roles may be requested.
     */
    @Transactional
    public AuthDtos.UserResponse signup(AuthDtos.SignupRequest request) {
        if (!SELF_SERVICE_ROLES.contains(request.requestedRole())) {
            throw new BusinessException(
                    "Administrator accounts can only be created by an existing administrator.");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new BusinessException("Passwords do not match");
        }
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Email already registered");
        }
        RoleEntity role = requireRole(request.requestedRole());

        User user = User.builder()
                .username(request.username().trim())
                .email(request.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .phone(request.phone().trim())
                .active(false)
                .build();
        user.getRoles().add(role);
        user.applyStatus(AccountStatus.PENDING);
        userRepository.save(user);

        auditService.log("USER_REGISTERED", "USER", user.getId(),
                "Pending registration " + user.getUsername() + " for role " + role.getRoleName());
        return UserMapper.toResponse(user);
    }

    /** Account created by an administrator: active immediately, any role. */
    @Transactional
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("Email already registered");
        }
        RoleEntity role = requireRole(request.role());

        User user = User.builder()
                .username(request.username().trim())
                .email(request.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .phone(request.phone() == null ? null : request.phone().trim())
                .active(true)
                .build();
        user.getRoles().add(role);
        user.applyStatus(AccountStatus.ACTIVE);
        userRepository.save(user);

        auditService.log("USER_CREATED", "USER", user.getId(),
                "Created user " + user.getUsername() + " with role " + role.getRoleName());
        return UserMapper.toResponse(user);
    }

    // ------------------------------------------------- admin approval flow

    @Transactional(readOnly = true)
    public Page<AuthDtos.UserResponse> pendingUsers(Pageable pageable) {
        return userRepository.findByAccountStatus(AccountStatus.PENDING, pageable)
                .map(UserMapper::toResponse);
    }

    @Transactional
    public AuthDtos.UserResponse approve(Long userId, String actingUsername) {
        User user = requirePending(userId);
        user.applyStatus(AccountStatus.ACTIVE);
        userRepository.save(user);
        auditService.log("USER_APPROVED", "USER", user.getId(),
                "Approved " + user.getUsername() + " by " + actingUsername);
        return UserMapper.toResponse(user);
    }

    @Transactional
    public AuthDtos.UserResponse reject(Long userId, String actingUsername) {
        User user = requirePending(userId);
        user.applyStatus(AccountStatus.REJECTED);
        userRepository.save(user);
        auditService.log("USER_REJECTED", "USER", user.getId(),
                "Rejected " + user.getUsername() + " by " + actingUsername);
        return UserMapper.toResponse(user);
    }

    /**
     * Replaces the roles of an account. An administrator cannot change their own
     * role and the last active administrator can never be demoted.
     */
    @Transactional
    public AuthDtos.UserResponse changeRole(Long userId, Role role, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getUsername().equals(actingUsername)) {
            throw new BusinessException("You cannot change your own role.");
        }
        if (user.hasRole(Role.ADMIN) && role != Role.ADMIN && isLastActiveAdmin(user)) {
            throw new BusinessException("At least one active administrator must remain.");
        }
        RoleEntity roleEntity = requireRole(role);
        user.getRoles().clear();
        user.getRoles().add(roleEntity);
        userRepository.save(user);

        auditService.log("USER_ROLE_CHANGED", "USER", user.getId(),
                "Role of " + user.getUsername() + " set to " + role + " by " + actingUsername);
        return UserMapper.toResponse(user);
    }

    private User requirePending(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.effectiveStatus() != AccountStatus.PENDING) {
            throw new BusinessException("This registration is not pending approval.");
        }
        return user;
    }

    private boolean isLastActiveAdmin(User target) {
        return userRepository.findAll().stream()
                .filter(u -> u.hasRole(Role.ADMIN) && u.effectiveStatus() == AccountStatus.ACTIVE)
                .count() <= 1;
    }

    @Transactional
    public AuthDtos.UserResponse setActive(Long userId, boolean active, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getUsername().equals(actingUsername) && !active) {
            throw new BusinessException("You cannot deactivate your own account");
        }
        if (!active && user.hasRole(Role.ADMIN) && isLastActiveAdmin(user)) {
            throw new BusinessException("At least one active administrator must remain.");
        }
        if (!active) {
            user.applyStatus(AccountStatus.DISABLED);
        } else {
            user.applyStatus(AccountStatus.ACTIVE);
        }
        userRepository.save(user);
        auditService.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER", user.getId(),
                "Account " + (active ? "activated" : "deactivated") + " for " + user.getUsername());
        return UserMapper.toResponse(user);
    }

    // ------------------------------------------------------------- password

    @Transactional
    public void changePassword(String username, AuthDtos.ChangePasswordRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        auditService.log("PASSWORD_CHANGED", "USER", user.getId(), "Password changed by user");
    }

    /**
     * Starts a reset. The response is deliberately identical for unknown addresses
     * so the endpoint cannot be used to discover registered emails. The raw token
     * is only returned when {@code staysphere.auth.reset-token-in-response} is on,
     * which is meant for local development without mail delivery.
     */
    @Transactional
    public AuthDtos.PasswordResetResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        String genericMessage =
                "If that email belongs to a StaySphere account, a reset link has been generated.";
        User user = userRepository.findByEmailIgnoreCase(request.email()).orElse(null);
        if (user == null || user.effectiveStatus() == AccountStatus.REJECTED) {
            return new AuthDtos.PasswordResetResponse(genericMessage, null);
        }

        String rawToken = newToken();
        resetTokenRepository.deleteByUserId(user.getId());
        resetTokenRepository.save(PasswordResetToken.builder()
                .tokenHash(sha256(rawToken))
                .userId(user.getId())
                .username(user.getUsername())
                .expiresAt(Instant.now().plus(RESET_TOKEN_TTL))
                .createdAt(LocalDateTime.now())
                .build());

        auditService.log("PASSWORD_RESET_REQUESTED", "USER", user.getId(),
                "Reset requested for " + user.getUsername());
        return new AuthDtos.PasswordResetResponse(genericMessage,
                resetTokenInResponse ? rawToken : null);
    }

    @Transactional(readOnly = true)
    public boolean isResetTokenUsable(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return false;
        }
        return resetTokenRepository.findById(sha256(rawToken.trim()))
                .map(token -> token.getExpiresAt().isAfter(Instant.now()))
                .orElse(false);
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BusinessException("Passwords do not match");
        }
        String hash = sha256(request.token().trim());
        PasswordResetToken token = resetTokenRepository.findById(hash)
                .orElseThrow(() -> new BusinessException(
                        "This reset link is invalid or has already been used."));
        if (!token.getExpiresAt().isAfter(Instant.now())) {
            resetTokenRepository.deleteById(hash);
            throw new BusinessException("This reset link has expired. Please request a new one.");
        }
        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new BusinessException("This reset link is no longer valid."));

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        // Every outstanding reset token for the account dies with this one.
        resetTokenRepository.deleteByUserId(user.getId());

        auditService.log("PASSWORD_RESET", "USER", user.getId(),
                "Password reset completed for " + user.getUsername());
    }

    // ---------------------------------------------------------------- users

    @Transactional(readOnly = true)
    public Page<AuthDtos.UserResponse> listUsers(String search, AccountStatus status, String role,
                                                Pageable pageable) {
        return userRepository.searchUsers(search, status, role, pageable).map(UserMapper::toResponse);
    }

    private RoleEntity requireRole(Role role) {
        return roleRepository.findByRoleName(role)
                .orElseThrow(() -> new ResourceNotFoundException("Role not configured: " + role));
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
