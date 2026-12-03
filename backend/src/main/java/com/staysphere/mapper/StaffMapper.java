package com.staysphere.mapper;

import com.staysphere.dto.StaffDtos;
import com.staysphere.entity.Staff;

public final class StaffMapper {

    private StaffMapper() {
    }

    public static StaffDtos.StaffResponse toResponse(Staff s) {
        return new StaffDtos.StaffResponse(
                s.getId(),
                s.getStaffCode(),
                s.getFirstName(),
                s.getLastName(),
                s.getFullName(),
                s.getPhone(),
                s.getEmail(),
                s.getDesignation(),
                s.getDepartment(),
                s.getShift(),
                s.getJoinedOn(),
                s.isActive(),
                s.getUser() == null ? null : s.getUser().getId());
    }
}
