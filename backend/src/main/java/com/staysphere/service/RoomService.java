package com.staysphere.service;

import com.staysphere.dto.RoomDtos;
import com.staysphere.entity.Room;
import com.staysphere.entity.RoomType;
import com.staysphere.enums.RoomStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.RoomMapper;
import com.staysphere.repository.RoomRepository;
import com.staysphere.repository.RoomTypeRepository;
import com.staysphere.repository.HousekeepingTaskRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final HousekeepingTaskRepository taskRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<RoomDtos.RoomResponse> search(String query, RoomStatus status, Long roomTypeId,
                                              Integer floor, Pageable pageable) {
        Specification<Room> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("roomNumber")),
                        "%" + query.trim().toLowerCase() + "%"));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (roomTypeId != null) {
                predicates.add(cb.equal(root.get("roomType").get("id"), roomTypeId));
            }
            if (floor != null) {
                predicates.add(cb.equal(root.get("floorNumber"), floor));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return roomRepository.findAll(spec, pageable).map(RoomMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public RoomDtos.RoomResponse get(Long id) {
        return RoomMapper.toResponse(require(id));
    }

    @Transactional
    public RoomDtos.RoomResponse create(RoomDtos.RoomRequest request) {
        String number = request.roomNumber().trim().toUpperCase();
        if (roomRepository.existsByRoomNumber(number)) {
            throw new ConflictException("Room number already exists: " + number);
        }
        RoomType type = roomTypeRepository.findById(request.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found"));
        if (request.maxCapacity() > type.getMaxCapacity() && request.maxCapacity() > 6) {
            throw new BusinessException("Capacity exceeds the physical limit for this room");
        }
        Room room = Room.builder()
                .roomNumber(number)
                .roomType(type)
                .floorNumber(request.floorNumber())
                .maxCapacity(request.maxCapacity())
                .tariff(request.tariff())
                .status(request.status() == null ? RoomStatus.AVAILABLE : request.status())
                .notes(request.notes())
                .build();
        roomRepository.save(room);
        auditService.log("ROOM_CREATED", "ROOM", room.getId(), "Created room " + number);
        return RoomMapper.toResponse(room);
    }

    @Transactional
    public RoomDtos.RoomResponse update(Long id, RoomDtos.RoomRequest request) {
        Room room = require(id);
        String number = request.roomNumber().trim().toUpperCase();
        roomRepository.findByRoomNumber(number).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Another room already uses number " + number);
            }
        });
        RoomType type = roomTypeRepository.findById(request.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("Room type not found"));

        room.setRoomNumber(number);
        room.setRoomType(type);
        room.setFloorNumber(request.floorNumber());
        room.setMaxCapacity(request.maxCapacity());
        room.setTariff(request.tariff());
        room.setNotes(request.notes());
        if (request.status() != null) {
            applyStatus(room, request.status());
        }
        roomRepository.save(room);
        auditService.log("ROOM_UPDATED", "ROOM", room.getId(), "Updated room " + number);
        return RoomMapper.toResponse(room);
    }

    @Transactional
    public RoomDtos.RoomResponse updateStatus(Long id, RoomStatus status) {
        Room room = require(id);
        applyStatus(room, status);
        roomRepository.save(room);
        auditService.log("ROOM_STATUS_CHANGED", "ROOM", room.getId(),
                "Room " + room.getRoomNumber() + " set to " + status);
        return RoomMapper.toResponse(room);
    }

    /**
     * A room may only be declared AVAILABLE when no cleaning or maintenance work is open,
     * and OCCUPIED is driven by check-in rather than manual edits.
     */
    private void applyStatus(Room room, RoomStatus status) {
        if (status == RoomStatus.OCCUPIED && room.getStatus() != RoomStatus.OCCUPIED) {
            throw new BusinessException("Occupied status is set automatically by guest check-in");
        }
        if (status == RoomStatus.AVAILABLE && taskRepository.countOpenForRoom(room.getId()) > 0) {
            throw new BusinessException(
                    "Room " + room.getRoomNumber() + " still has open housekeeping tasks");
        }
        room.setStatus(status);
    }

    @Transactional(readOnly = true)
    public RoomDtos.AvailabilityResponse availability(LocalDate checkIn, LocalDate checkOut, Long roomTypeId) {
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("Both check-in and check-out dates are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("Check-out must be after check-in");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BusinessException("Check-in date cannot be in the past");
        }
        List<Room> rooms = roomTypeId == null
                ? roomRepository.findAvailable(checkIn, checkOut)
                : roomRepository.findAvailableByType(checkIn, checkOut, roomTypeId);
        return new RoomDtos.AvailabilityResponse(checkIn, checkOut, rooms.size(),
                rooms.stream().map(RoomMapper::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<RoomDtos.RoomTypeResponse> roomTypes() {
        return roomTypeRepository.findAll().stream()
                .map(t -> RoomMapper.toResponse(t, roomRepository.countByRoomTypeId(t.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public RoomDtos.RoomSummary summary() {
        long total = roomRepository.count();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (RoomStatus status : RoomStatus.values()) {
            byStatus.put(status.name(), roomRepository.countByStatus(status));
        }
        return new RoomDtos.RoomSummary(total, byStatus, roomTypes());
    }

    @Transactional(readOnly = true)
    public Room require(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + id));
    }
}
