package com.staysphere.controller;

import com.staysphere.dto.StaffDtos;
import com.staysphere.service.StaffService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;

    @GetMapping
    public ResponseEntity<PageResponse<StaffDtos.StaffResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) Boolean active,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                staffService.search(search, department, active, pageable), d -> d));
    }

    @GetMapping("/active")
    public ResponseEntity<List<StaffDtos.StaffResponse>> active() {
        return ResponseEntity.ok(staffService.active());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StaffDtos.StaffResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(staffService.get(id));
    }

    @PostMapping
    public ResponseEntity<StaffDtos.StaffResponse> create(@Valid @RequestBody StaffDtos.StaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(staffService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StaffDtos.StaffResponse> update(@PathVariable Long id,
                                                          @Valid @RequestBody StaffDtos.StaffRequest request) {
        return ResponseEntity.ok(staffService.update(id, request));
    }
}
