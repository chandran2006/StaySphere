package com.staysphere.controller;

import com.staysphere.dto.InventoryDtos;
import com.staysphere.service.InventoryService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/amenities")
@RequiredArgsConstructor
public class AmenityController {

    private final InventoryService inventoryService;

    @GetMapping
    public ResponseEntity<PageResponse<InventoryDtos.AmenityResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean lowStock,
            @RequestParam(required = false) Boolean active,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                inventoryService.search(search, lowStock, active, pageable), d -> d));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryDtos.AmenityResponse>> lowStock() {
        return ResponseEntity.ok(inventoryService.lowStock());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryDtos.AmenityResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.get(id));
    }

    @PostMapping
    public ResponseEntity<InventoryDtos.AmenityResponse> create(
            @Valid @RequestBody InventoryDtos.AmenityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InventoryDtos.AmenityResponse> update(
            @PathVariable Long id, @Valid @RequestBody InventoryDtos.AmenityRequest request) {
        return ResponseEntity.ok(inventoryService.update(id, request));
    }
}
