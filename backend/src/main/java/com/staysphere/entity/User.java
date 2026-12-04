package com.staysphere.entity;

import com.staysphere.enums.AccountStatus;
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

    /** Legacy flag kept for existing documents; kept in sync with {@link #accountStatus}. */
    private boolean active = true;

    /** Source of truth for sign-in eligibility (null on documents written before it existed). */
    private AccountStatus accountStatus;

    @DBRef
    @Builder.Default
    private Set<RoleEntity> roles = new HashSet<>();

    private LocalDateTime lastLoginAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        if (accountStatus == null) {
            accountStatus = active ? AccountStatus.ACTIVE : AccountStatus.DISABLED;
        }
        active = accountStatus == AccountStatus.ACTIVE;
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    /** Status for an existing document, treating pre-migration rows as active/disabled. */
    public AccountStatus effectiveStatus() {
        if (accountStatus != null) {
            return accountStatus;
        }
        return active ? AccountStatus.ACTIVE : AccountStatus.DISABLED;
    }

    /** Sets the status and keeps the legacy {@code active} flag consistent with it. */
    public void applyStatus(AccountStatus status) {
        this.accountStatus = status;
        this.active = status == AccountStatus.ACTIVE;
    }

    public boolean hasRole(Role role) {
        return roles.stream().anyMatch(r -> r.getRoleName() == role);
    }
}
