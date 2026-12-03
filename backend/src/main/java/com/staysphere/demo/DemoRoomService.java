package com.staysphere.demo;

import com.staysphere.dto.RoomDtos;
import com.staysphere.enums.RoomStatus;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.RoomService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Profile("demo")
@Primary
public class DemoRoomService extends RoomService {

    public DemoRoomService() {
        super(null, null, null, null);
    }

    @Override
    public Page<RoomDtos.RoomResponse> search(String query, RoomStatus status, Long roomTypeId,
                                              Integer floor, Pageable pageable) {
        List<RoomDtos.RoomResponse> filtered = DemoDataStore.ROOMS.stream()
                .filter(r -> status == null || r.status() == status)
                .filter(r -> roomTypeId == null || r.roomTypeId().equals(roomTypeId))
                .filter(r -> floor == null || r.floorNumber().equals(floor))
                .filter(r -> query == null || query.isBlank()
                        || r.roomNumber().contains(query))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<RoomDtos.RoomResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public RoomDtos.RoomResponse get(Long id) {
        return DemoDataStore.ROOMS.stream().filter(r -> r.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
    }

    @Override
    public RoomDtos.RoomResponse create(RoomDtos.RoomRequest request) {
        throw new com.staysphere.exception.BusinessException("Room creation is not available in demo mode");
    }

    @Override
    public RoomDtos.RoomResponse update(Long id, RoomDtos.RoomRequest request) {
        throw new com.staysphere.exception.BusinessException("Room update is not available in demo mode");
    }

    @Override
    public RoomDtos.RoomResponse updateStatus(Long id, RoomStatus status) {
        throw new com.staysphere.exception.BusinessException("Room status update is not available in demo mode");
    }

    @Override
    public RoomDtos.AvailabilityResponse availability(LocalDate checkIn, LocalDate checkOut, Long roomTypeId) {
        List<RoomDtos.RoomResponse> available = DemoDataStore.ROOMS.stream()
                .filter(r -> r.status() == RoomStatus.AVAILABLE)
                .filter(r -> roomTypeId == null || r.roomTypeId().equals(roomTypeId))
                .toList();
        return new RoomDtos.AvailabilityResponse(checkIn, checkOut, available.size(), available);
    }

    @Override
    public List<RoomDtos.RoomTypeResponse> roomTypes() {
        return DemoDataStore.ROOM_TYPES;
    }

    @Override
    public RoomDtos.RoomSummary summary() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (RoomStatus s : RoomStatus.values()) {
            long count = DemoDataStore.ROOMS.stream().filter(r -> r.status() == s).count();
            byStatus.put(s.name(), count);
        }
        return new RoomDtos.RoomSummary(120L, byStatus, DemoDataStore.ROOM_TYPES);
    }
}
