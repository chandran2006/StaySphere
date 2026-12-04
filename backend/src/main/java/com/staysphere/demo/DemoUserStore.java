package com.staysphere.demo;

import com.staysphere.dto.AuthDtos;
import com.staysphere.enums.Role;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Single source of truth for the four demo accounts.
 * No database required.
 *
 * <p>The demo password is {@value #RAW_PASSWORD} for every account. The BCrypt
 * hash is derived at class-load rather than hard-coded: the literal that used
 * to live here was the well-known hash of "password", so no demo account could
 * actually authenticate.</p>
 */
public final class DemoUserStore {

    /** Shared password for all four demo accounts. */
    public static final String RAW_PASSWORD = "StaySphere@123";

    /** BCrypt (cost 10) hash of {@link #RAW_PASSWORD}, derived once per JVM. */
    static final String HASH = new BCryptPasswordEncoder().encode(RAW_PASSWORD);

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
                    List.of(role.name()), null, LocalDateTime.of(2024, 1, 1, 0, 0), "ACTIVE");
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
