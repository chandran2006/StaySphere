package com.staysphere.entity;

import com.staysphere.enums.Priority;
import com.staysphere.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Cleaning task (collection {@code housekeeping_tasks}). A room returns to AVAILABLE only via completion. */
@Document(collection = "housekeeping_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HousekeepingTask implements PersistableDocument {

    @Id
    private Long id;

    @DBRef
    private Room room;

    @DBRef
    private Staff assignedStaff;

    private String taskDescription;

    private Priority priority;

    private TaskStatus status;

    private LocalDate assignedDate;

    private LocalDate dueDate;

    private LocalDateTime completionDate;

    @DBRef
    private User createdBy;

    private String notes;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (assignedDate == null) {
            assignedDate = LocalDate.now();
        }
    }
}
