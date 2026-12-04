package com.staysphere.mapper;

import com.staysphere.dto.AuthDtos;
import com.staysphere.entity.User;

import java.util.Comparator;
import java.util.List;

public final class UserMapper {

    private UserMapper() {
    }

    public static AuthDtos.UserResponse toResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getRoleName().name())
                .sorted(Comparator.naturalOrder())
                .toList();
        return new AuthDtos.UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.isActive(),
                roles,
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.effectiveStatus().name());
    }
}
