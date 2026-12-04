package com.staysphere.entity;

import com.staysphere.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** Application login account (collection {@code users}). Never exposes passwordHash in responses. */
@Document(collection = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User implements PersistableDocument {

    @Id
    private Long id;

    private String username;

    private String email;

    private String passwordHash;

    private String fullName;

    private String phone;

    private boolean active = true;

    @DBRef
    @Builder.Default
    private Set<RoleEntity> roles = new HashSet<>();

    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    public boolean hasRole(Role role) {
        return roles.stream().anyMatch(r -> r.getRoleName() == role);
    }
}
