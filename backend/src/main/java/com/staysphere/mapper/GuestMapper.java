package com.staysphere.mapper;

import com.staysphere.dto.GuestDtos;
import com.staysphere.entity.Guest;

public final class GuestMapper {

    private GuestMapper() {
    }

    public static GuestDtos.GuestResponse toResponse(Guest g) {
        return new GuestDtos.GuestResponse(
                g.getId(),
                g.getFirstName(),
                g.getLastName(),
                g.getFullName(),
                g.getEmail(),
                g.getPhone(),
                g.getAddress(),
                g.getIdProofType(),
                g.getIdProofNumber(),
                g.isActive(),
                g.getCreatedAt());
    }
}
