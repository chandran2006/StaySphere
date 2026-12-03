package com.staysphere.mapper;

import com.staysphere.dto.VendorDtos;
import com.staysphere.entity.Vendor;

public final class VendorMapper {

    private VendorMapper() {
    }

    public static VendorDtos.VendorResponse toResponse(Vendor v) {
        return new VendorDtos.VendorResponse(
                v.getId(),
                v.getVendorName(),
                v.getContactPerson(),
                v.getPhone(),
                v.getEmail(),
                v.getAddress(),
                v.getStatus(),
                v.getCreatedAt());
    }
}
