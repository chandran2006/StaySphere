package com.staysphere.demo;

import com.staysphere.dto.AuthDtos;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.security.JwtUtil;
import com.staysphere.service.AuditService;
import com.staysphere.service.AuthService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Demo-profile AuthService: authenticates against DemoUserStore, issues real JWTs.
 * No database access. @Primary overrides the JPA-backed AuthService.
 */
@Service
@Profile("demo")
@Primary
public class DemoAuthService extends AuthService {

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    public DemoAuthService(PasswordEncoder passwordEncoder,
                           JwtUtil jwtUtil,
                           AuditService auditService) {
        super(null, null, null, null, null, null, null, null, null, false);
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.auditService = auditService;
    }

    @Override
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        DemoUserStore.DemoUser du = DemoUserStore.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!passwordEncoder.matches(request.password(), du.passwordHash())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        auditService.log("LOGIN", "USER", du.id(), "Demo login: " + du.username());
        return issueTokens(du);
    }

    @Override
    public AuthDtos.AuthResponse refresh(AuthDtos.RefreshRequest request) {
        String username;
        try {
            if (!JwtUtil.TYPE_REFRESH.equals(jwtUtil.extractTokenType(request.refreshToken()))) {
                throw new BusinessException("A refresh token is required");
            }
            username = jwtUtil.extractUsername(request.refreshToken());
        } catch (BusinessException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }
        DemoUserStore.DemoUser du = DemoUserStore.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        return issueTokens(du);
    }

    @Override
    public AuthDtos.UserResponse me(String username) {
        return DemoUserStore.findByUsername(username)
                .map(DemoUserStore.DemoUser::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Override
    public void logout(String username) {
        auditService.log("LOGOUT", "USER", null, "Demo logout: " + username);
    }

    @Override
    public Page<AuthDtos.UserResponse> listUsers(String search, com.staysphere.enums.AccountStatus status,
                                                String role, Pageable pageable) {
        List<AuthDtos.UserResponse> all = DemoUserStore.all().stream()
                .filter(u -> search == null || search.isBlank()
                        || u.username().contains(search.toLowerCase())
                        || u.fullName().toLowerCase().contains(search.toLowerCase()))
                .map(DemoUserStore.DemoUser::toResponse)
                .toList();
        return new PageImpl<>(all, pageable, all.size());
    }

    @Override
    public AuthDtos.UserResponse setActive(Long userId, boolean active, String actingUsername) {
        throw new BusinessException("User management is not available in demo mode");
    }

    @Override
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        throw new BusinessException("Registration is not available in demo mode");
    }

    @Override
    public AuthDtos.UserResponse signup(AuthDtos.SignupRequest request) {
        throw new BusinessException("Staff registration is not available in demo mode");
    }

    @Override
    public Page<AuthDtos.UserResponse> pendingUsers(Pageable pageable) {
        throw new BusinessException("User management is not available in demo mode");
    }

    @Override
    public AuthDtos.UserResponse approve(Long userId, String actingUsername) {
        throw new BusinessException("User management is not available in demo mode");
    }

    @Override
    public AuthDtos.UserResponse reject(Long userId, String actingUsername) {
        throw new BusinessException("User management is not available in demo mode");
    }

    @Override
    public AuthDtos.UserResponse changeRole(Long userId, com.staysphere.enums.Role role,
                                            String actingUsername) {
        throw new BusinessException("User management is not available in demo mode");
    }

    @Override
    public AuthDtos.PasswordResetResponse forgotPassword(AuthDtos.ForgotPasswordRequest request) {
        throw new BusinessException("Password reset is not available in demo mode");
    }

    @Override
    public boolean isResetTokenUsable(String rawToken) {
        return false;
    }

    @Override
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        throw new BusinessException("Password reset is not available in demo mode");
    }

    @Override
    public void changePassword(String username, AuthDtos.ChangePasswordRequest request) {
        throw new BusinessException("Password changes are not available in demo mode");
    }

    private AuthDtos.AuthResponse issueTokens(DemoUserStore.DemoUser du) {
        UserDetails details = User.builder()
                .username(du.username())
                .password(du.passwordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + du.role().name())))
                .build();
        String access = jwtUtil.generateAccessToken(details);
        String refresh = jwtUtil.generateRefreshToken(details);
        return new AuthDtos.AuthResponse(access, refresh, "Bearer",
                jwtUtil.getExpirationMs(), du.toResponse());
    }
}
