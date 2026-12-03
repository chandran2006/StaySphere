package com.staysphere.mapper;

import com.staysphere.dto.RoomDtos;
import com.staysphere.entity.Room;
import com.staysphere.entity.RoomType;

public final class RoomMapper {

    private RoomMapper() {
    }

    public static RoomDtos.RoomResponse toResponse(Room r) {
        return new RoomDtos.RoomResponse(
                r.getId(),
                r.getRoomNumber(),
                r.getRoomType().getId(),
                r.getRoomType().getTypeName(),
                r.getFloorNumber(),
                r.getMaxCapacity(),
                r.getTariff(),
                r.getStatus(),
                r.getNotes());
    }

    public static RoomDtos.RoomTypeResponse toResponse(RoomType t, long roomCount) {
        return new RoomDtos.RoomTypeResponse(
                t.getId(),
                t.getTypeName(),
                t.getDescription(),
                t.getBaseTariff(),
                t.getMaxCapacity(),
                t.getAmenities(),
                roomCount);
    }
}
