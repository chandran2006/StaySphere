package com.staysphere.entity;

import com.staysphere.enums.MaintenanceStatus;
import com.staysphere.enums.Priority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/** Maintenance issue reported against a room (collection {@code maintenance_requests}). */
@Document(collection = "maintenance_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceRequest implements PersistableDocument {

    @Id
    private Long id;

    @DBRef
    private Room room;

    private String issueDescription;

    private Priority priority;

    private MaintenanceStatus status;

    @DBRef
    private User reportedBy;

    private LocalDateTime reportedAt;

    private LocalDateTime resolvedAt;

    private String resolutionNotes;

    @Override
    public void beforeSave() {
        if (reportedAt == null) {
            reportedAt = LocalDateTime.now();
        }
    }
}
