package com.staysphere.controller;

import com.staysphere.dto.RoomDtos;
import com.staysphere.enums.RoomStatus;
import com.staysphere.service.RoomService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<PageResponse<RoomDtos.RoomResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RoomStatus status,
            @RequestParam(required = false) Long roomTypeId,
            @RequestParam(required = false) Integer floor,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                roomService.search(search, status, roomTypeId, floor, pageable), d -> d));
    }

    @GetMapping("/availability")
    public ResponseEntity<RoomDtos.AvailabilityResponse> availability(
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(required = false) Long roomTypeId) {
        return ResponseEntity.ok(roomService.availability(checkIn, checkOut, roomTypeId));
    }

    @GetMapping("/types")
    public ResponseEntity<List<RoomDtos.RoomTypeResponse>> types() {
        return ResponseEntity.ok(roomService.roomTypes());
    }

    @GetMapping("/summary")
    public ResponseEntity<RoomDtos.RoomSummary> summary() {
        return ResponseEntity.ok(roomService.summary());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomDtos.RoomResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomDtos.RoomResponse> create(@Valid @RequestBody RoomDtos.RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<RoomDtos.RoomResponse> update(@PathVariable Long id,
                                                        @Valid @RequestBody RoomDtos.RoomRequest request) {
        return ResponseEntity.ok(roomService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'HOUSEKEEPING')")
    public ResponseEntity<RoomDtos.RoomResponse> status(@PathVariable Long id,
                                                        @Valid @RequestBody RoomDtos.RoomStatusRequest request) {
        return ResponseEntity.ok(roomService.updateStatus(id, request.status()));
    }
}
