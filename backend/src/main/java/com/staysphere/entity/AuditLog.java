package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/** Security/business audit trail (collection {@code audit_logs}). */
@Document(collection = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog implements PersistableDocument {

    @Id
    private Long id;

    private Long userId;

    private String username;

    private String action;

    private String entityType;

    private String entityId;

    private String details;

    private String ipAddress;

    private LocalDateTime createdAt;

    @Override
    public void beforeSave() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
