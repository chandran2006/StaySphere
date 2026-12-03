package com.staysphere.controller;

import com.staysphere.dto.HousekeepingDtos;
import com.staysphere.dto.StaffDtos;
import com.staysphere.enums.MaintenanceStatus;
import com.staysphere.enums.Priority;
import com.staysphere.enums.TaskStatus;
import com.staysphere.service.HousekeepingService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/housekeeping")
@RequiredArgsConstructor
public class HousekeepingController {

    private final HousekeepingService housekeepingService;

    @GetMapping("/tasks")
    public ResponseEntity<PageResponse<HousekeepingDtos.TaskResponse>> tasks(
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) Long staffId,
            @RequestParam(defaultValue = "false") boolean mineOnly,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                housekeepingService.search(status, priority, roomId, staffId, mineOnly, pageable), d -> d));
    }

    @GetMapping("/tasks/{id}")
    public ResponseEntity<HousekeepingDtos.TaskResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(housekeepingService.get(id));
    }

    @PostMapping("/tasks")
    public ResponseEntity<HousekeepingDtos.TaskResponse> create(
            @Valid @RequestBody HousekeepingDtos.TaskCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(housekeepingService.create(request));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<HousekeepingDtos.TaskResponse> update(
            @PathVariable Long id, @Valid @RequestBody HousekeepingDtos.TaskUpdateRequest request) {
        return ResponseEntity.ok(housekeepingService.update(id, request));
    }

    @PostMapping("/tasks/{id}/start")
    public ResponseEntity<HousekeepingDtos.TaskResponse> start(@PathVariable Long id) {
        return ResponseEntity.ok(housekeepingService.start(id));
    }

    @PostMapping("/tasks/{id}/complete")
    public ResponseEntity<HousekeepingDtos.TaskResponse> complete(
            @PathVariable Long id,
            @RequestBody(required = false) HousekeepingDtos.CompleteTaskRequest request) {
        return ResponseEntity.ok(housekeepingService.complete(id, request == null ? null : request.notes()));
    }

    @GetMapping("/staff")
    public ResponseEntity<List<StaffDtos.StaffResponse>> staff() {
        return ResponseEntity.ok(housekeepingService.housekeepingStaff());
    }

    @GetMapping("/rooms-awaiting-cleaning")
    public ResponseEntity<List<HousekeepingDtos.TaskResponse>> awaitingCleaning() {
        return ResponseEntity.ok(housekeepingService.roomsAwaitingCleaning());
    }

    @GetMapping("/maintenance")
    public ResponseEntity<List<HousekeepingDtos.MaintenanceResponse>> maintenance(
            @RequestParam(required = false) MaintenanceStatus status) {
        return ResponseEntity.ok(housekeepingService.maintenanceRequests(status));
    }

    @PostMapping("/maintenance")
    public ResponseEntity<HousekeepingDtos.MaintenanceResponse> reportMaintenance(
            @Valid @RequestBody HousekeepingDtos.MaintenanceCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(housekeepingService.reportIssue(request));
    }

    @PutMapping("/maintenance/{id}")
    public ResponseEntity<HousekeepingDtos.MaintenanceResponse> updateMaintenance(
            @PathVariable Long id,
            @Valid @RequestBody HousekeepingDtos.MaintenanceUpdateRequest request) {
        return ResponseEntity.ok(housekeepingService.updateMaintenance(id, request));
    }
}
