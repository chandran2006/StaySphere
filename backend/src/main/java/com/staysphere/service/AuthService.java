package com.staysphere.service;

import com.staysphere.dto.AuthDtos;
import com.staysphere.entity.RoleEntity;
import com.staysphere.entity.User;
import com.staysphere.enums.Role;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.UserMapper;
import com.staysphere.repository.RoleRepository;
import com.staysphere.repository.UserRepository;
import com.staysphere.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    protected AuthService(UserRepository ur, RoleRepository rr, PasswordEncoder pe,
                          AuthenticationManager am, UserDetailsService uds,
                          JwtUtil jwt, AuditService audit) {
        this.userRepository = ur;
        this.roleRepository = rr;
        this.passwordEncoder = pe;
        this.authenticationManager = am;
        this.userDetailsService = uds;
        this.jwtUtil = jwt;
        this.auditService = audit;
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid username or password");
        }

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
        if (!user.isActive()) {
            throw new BusinessException("This account is deactivated. Contact the administrator.");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        AuthDtos.AuthResponse response = issueTokens(user.getUsername(), user);
        auditService.log("LOGIN", "USER", user.getId(), "Successful login for " + user.getUsername());
        return response;
    }

    @Transactional(readOnly = true)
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

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!user.isActive()) {
            throw new BusinessException("This account is deactivated");
        }
        return issueTokens(username, user);
    }

    private AuthDtos.AuthResponse issueTokens(String username, User user) {
        UserDetails details = userDetailsService.loadUserByUsername(username);
        String access = jwtUtil.generateAccessToken(details);
        String refresh = jwtUtil.generateRefreshToken(details);
        return new AuthDtos.AuthResponse(access, refresh, "Bearer",
                jwtUtil.getExpirationMs(), UserMapper.toResponse(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserResponse me(String username) {
        return UserMapper.toResponse(userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found")));
    }

    @Transactional
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email already registered");
        }
        RoleEntity role = roleRepository.findByRoleName(request.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not configured: " + request.role()));

        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .phone(request.phone())
                .active(true)
                .build();
        user.getRoles().add(role);
        userRepository.save(user);

        auditService.log("USER_CREATED", "USER", user.getId(),
                "Created user " + user.getUsername() + " with role " + role.getRoleName());
        return UserMapper.toResponse(user);
    }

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

    @Transactional(readOnly = true)
    public Page<AuthDtos.UserResponse> listUsers(String search, Pageable pageable) {
        Specification<User> spec = Specification.where(null);
        if (search != null && !search.isBlank()) {
            String term = "%" + search.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("username")), term),
                    cb.like(cb.lower(root.get("fullName")), term),
                    cb.like(cb.lower(root.get("email")), term)));
        }
        return userRepository.findAll(spec, pageable).map(UserMapper::toResponse);
    }

    @Transactional
    public AuthDtos.UserResponse setActive(Long userId, boolean active, String actingUsername) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getUsername().equals(actingUsername) && !active) {
            throw new BusinessException("You cannot deactivate your own account");
        }
        user.setActive(active);
        userRepository.save(user);
        auditService.log(active ? "USER_ACTIVATED" : "USER_DEACTIVATED", "USER", user.getId(),
                "Account " + (active ? "activated" : "deactivated") + " for " + user.getUsername());
        return UserMapper.toResponse(user);
    }

    @Transactional
    public void logout(String username) {
        auditService.log("LOGOUT", "USER", null, "User " + username + " logged out");
    }
}
