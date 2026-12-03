package com.staysphere.demo;

import com.staysphere.dto.AuthDtos;
import com.staysphere.enums.Role;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Single source of truth for the four demo accounts.
 * No database required. BCrypt hash of "StaySphere@123" (cost 10).
 */
public final class DemoUserStore {

    // BCrypt hash of "StaySphere@123" — generated once, verified at startup
    static final String HASH =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    public record DemoUser(
            Long id,
            String username,
            String email,
            String fullName,
            String phone,
            String passwordHash,
            Role role) {

        public AuthDtos.UserResponse toResponse() {
            return new AuthDtos.UserResponse(
                    id, username, email, fullName, phone, true,
                    List.of(role.name()), null, LocalDateTime.of(2024, 1, 1, 0, 0));
        }
    }

    private static final List<DemoUser> USERS = List.of(
            new DemoUser(1L, "admin",        "admin@staysphere.local",
                    "Arjun Menon",    "9845001001", HASH, Role.ADMIN),
            new DemoUser(2L, "reception",    "reception@staysphere.local",
                    "Priya Sundaram", "9845001002", HASH, Role.RECEPTION),
            new DemoUser(3L, "housekeeping", "housekeeping@staysphere.local",
                    "Kavitha Raman",  "9845001003", HASH, Role.HOUSEKEEPING),
            new DemoUser(4L, "purchase",     "purchase@staysphere.local",
                    "Suresh Babu",    "9845001004", HASH, Role.PURCHASE)
    );

    private static final Map<String, DemoUser> BY_USERNAME;

    static {
        Map<String, DemoUser> map = new HashMap<>();
        USERS.forEach(u -> map.put(u.username(), u));
        BY_USERNAME = Map.copyOf(map);
    }

    private DemoUserStore() {}

    public static Optional<DemoUser> findByUsername(String username) {
        return Optional.ofNullable(BY_USERNAME.get(username));
    }

    public static List<DemoUser> all() {
        return USERS;
    }
}
