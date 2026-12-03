package com.staysphere.controller;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.dto.VendorDtos;
import com.staysphere.enums.VendorStatus;
import com.staysphere.service.VendorService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendors")
@RequiredArgsConstructor
public class VendorController {

    private final VendorService vendorService;

    @GetMapping
    public ResponseEntity<PageResponse<VendorDtos.VendorResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) VendorStatus status,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(vendorService.search(search, status, pageable), d -> d));
    }

    @GetMapping("/active")
    public ResponseEntity<List<VendorDtos.VendorResponse>> active() {
        return ResponseEntity.ok(vendorService.activeVendors());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VendorDtos.VendorResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(vendorService.get(id));
    }

    @PostMapping
    public ResponseEntity<VendorDtos.VendorResponse> create(@Valid @RequestBody VendorDtos.VendorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vendorService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VendorDtos.VendorResponse> update(@PathVariable Long id,
                                                            @Valid @RequestBody VendorDtos.VendorRequest request) {
        return ResponseEntity.ok(vendorService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<VendorDtos.VendorResponse> setStatus(
            @PathVariable Long id, @Valid @RequestBody VendorDtos.VendorStatusRequest request) {
        return ResponseEntity.ok(vendorService.setStatus(id, request.status()));
    }

    @GetMapping("/{id}/purchase-orders")
    public ResponseEntity<List<PurchaseDtos.PurchaseOrderResponse>> purchaseOrders(@PathVariable Long id) {
        return ResponseEntity.ok(vendorService.purchaseHistory(id));
    }
}
