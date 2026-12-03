package com.staysphere.config;

import com.staysphere.entity.RoleEntity;
import com.staysphere.enums.Role;
import com.staysphere.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Inserts the four application roles when they are missing.
 * Idempotent on Oracle and H2.
 * Runs whenever a datasource is configured (both dev and production profiles).
 */
@Component
@Order(1)
@RequiredArgsConstructor
public class RoleInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (Role role : Role.values()) {
            if (roleRepository.findByRoleName(role).isEmpty()) {
                roleRepository.save(RoleEntity.builder()
                        .roleName(role)
                        .description(switch (role) {
                            case ADMIN -> "Full hotel administration and financial oversight";
                            case RECEPTION -> "Front desk: guests, bookings, check-in/out and billing";
                            case HOUSEKEEPING -> "Room cleaning, task updates and maintenance reporting";
                            case PURCHASE -> "Amenities, vendors and purchase orders";
                        })
                        .build());
            }
        }
    }
}
