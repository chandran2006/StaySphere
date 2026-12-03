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

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/stock-in")
    public ResponseEntity<InventoryDtos.AmenityResponse> stockIn(
            @Valid @RequestBody InventoryDtos.StockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.stockIn(request));
    }

    @PostMapping("/stock-out")
    public ResponseEntity<InventoryDtos.AmenityResponse> stockOut(
            @Valid @RequestBody InventoryDtos.StockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.stockOut(request));
    }

    @GetMapping("/transactions")
    public ResponseEntity<PageResponse<InventoryDtos.InventoryTxnResponse>> transactions(
            @RequestParam(required = false) Long amenityId, Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(inventoryService.transactions(amenityId, pageable), d -> d));
    }
}
