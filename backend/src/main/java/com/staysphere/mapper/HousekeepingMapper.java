package com.staysphere.mapper;

import com.staysphere.dto.HousekeepingDtos;
import com.staysphere.entity.HousekeepingTask;
import com.staysphere.entity.MaintenanceRequest;

public final class HousekeepingMapper {

    private HousekeepingMapper() {
    }

    public static HousekeepingDtos.TaskResponse toResponse(HousekeepingTask t) {
        return new HousekeepingDtos.TaskResponse(
                t.getId(),
                t.getRoom().getId(),
                t.getRoom().getRoomNumber(),
                t.getRoom().getRoomType().getTypeName(),
                t.getAssignedStaff() == null ? null : t.getAssignedStaff().getId(),
                t.getAssignedStaff() == null ? null : t.getAssignedStaff().getFullName(),
                t.getTaskDescription(),
                t.getPriority(),
                t.getStatus(),
                t.getAssignedDate(),
                t.getDueDate(),
                t.getCompletionDate(),
                t.getNotes(),
                t.getCreatedAt());
    }

    public static HousekeepingDtos.MaintenanceResponse toResponse(MaintenanceRequest m) {
        return new HousekeepingDtos.MaintenanceResponse(
                m.getId(),
                m.getRoom().getId(),
                m.getRoom().getRoomNumber(),
                m.getIssueDescription(),
                m.getPriority(),
                m.getStatus(),
                m.getReportedBy() == null ? null : m.getReportedBy().getFullName(),
                m.getReportedAt(),
                m.getResolvedAt(),
                m.getResolutionNotes());
    }
}
