package com.staysphere.controller;

import com.staysphere.dto.AuthDtos;
import com.staysphere.enums.AccountStatus;
import com.staysphere.service.AuthService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @GetMapping
    public ResponseEntity<PageResponse<AuthDtos.UserResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String role,
            Pageable pageable) {
        return ResponseEntity.ok(
                PageResponse.of(authService.listUsers(search, status, role, pageable), d -> d));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AuthDtos.UserResponse> setStatus(@PathVariable Long id,
                                                           @Valid @RequestBody AuthDtos.StatusUpdateRequest request,
                                                           Authentication authentication) {
        return ResponseEntity.ok(authService.setActive(id, request.active(), authentication.getName()));
    }
}
