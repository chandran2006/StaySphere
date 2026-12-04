package com.staysphere.controller;

import com.staysphere.dto.AuthDtos;
import com.staysphere.service.AuthService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff registration approval and role administration.
 *
 * <p>Every endpoint here is restricted to ADMIN by
 * {@code SecurityConfig} ({@code /api/admin/**}); the acting administrator's
 * identity always comes from the authenticated JWT, never from the request body.</p>
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AuthService authService;

    @GetMapping("/pending")
    public ResponseEntity<PageResponse<AuthDtos.UserResponse>> pending(Pageable pageable) {
        return ResponseEntity.ok(
                PageResponse.of(authService.pendingUsers(pageable), user -> user));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<AuthDtos.UserResponse> approve(@PathVariable Long id,
                                                        Authentication authentication) {
        return ResponseEntity.ok(authService.approve(id, authentication.getName()));
    }

    @PatchMapping("/{id}/reject")
    public ResponseEntity<AuthDtos.UserResponse> reject(@PathVariable Long id,
                                                       Authentication authentication) {
        return ResponseEntity.ok(authService.reject(id, authentication.getName()));
    }

    @PatchMapping("/{id}/role")
    public ResponseEntity<AuthDtos.UserResponse> changeRole(
            @PathVariable Long id,
            @Valid @RequestBody AuthDtos.RoleUpdateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(
                authService.changeRole(id, request.role(), authentication.getName()));
    }
}
