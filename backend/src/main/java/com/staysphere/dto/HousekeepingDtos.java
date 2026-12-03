package com.staysphere.dto;

import com.staysphere.enums.MaintenanceStatus;
import com.staysphere.enums.Priority;
import com.staysphere.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class HousekeepingDtos {

    private HousekeepingDtos() {
    }

    public record TaskCreateRequest(
            @NotNull(message = "Room is required") Long roomId,
            Long staffId,
            @NotBlank(message = "Task description is required") @Size(max = 400) String taskDescription,
            Priority priority,
            LocalDate dueDate,
            @Size(max = 300) String notes) {
    }

    public record TaskUpdateRequest(
            Long staffId,
            @Size(max = 400) String taskDescription,
            Priority priority,
            TaskStatus status,
            LocalDate dueDate,
            @Size(max = 300) String notes) {
    }

    public record CompleteTaskRequest(@Size(max = 300) String notes) {
    }

    public record TaskResponse(
            Long id,
            Long roomId,
            String roomNumber,
            String roomType,
            Long staffId,
            String staffName,
            String taskDescription,
            Priority priority,
            TaskStatus status,
            LocalDate assignedDate,
            LocalDate dueDate,
            LocalDateTime completionDate,
            String notes,
            LocalDateTime createdAt) {
    }

    public record MaintenanceCreateRequest(
            @NotNull(message = "Room is required") Long roomId,
            @NotBlank(message = "Issue description is required") @Size(max = 500) String issueDescription,
            Priority priority,
            Boolean takeRoomOutOfService) {
    }

    public record MaintenanceUpdateRequest(
            MaintenanceStatus status,
            @Size(max = 400) String resolutionNotes) {
    }

    public record MaintenanceResponse(
            Long id,
            Long roomId,
            String roomNumber,
            String issueDescription,
            Priority priority,
            MaintenanceStatus status,
            String reportedBy,
            LocalDateTime reportedAt,
            LocalDateTime resolvedAt,
            String resolutionNotes) {
    }
}
