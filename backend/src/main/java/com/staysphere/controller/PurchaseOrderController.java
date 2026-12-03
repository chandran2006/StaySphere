package com.staysphere.controller;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.enums.PurchaseOrderStatus;
import com.staysphere.service.PurchaseOrderService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<PageResponse<PurchaseDtos.PurchaseOrderResponse>> list(
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) Long vendorId,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                purchaseOrderService.search(status, vendorId, search, pageable), d -> d));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.get(id));
    }

    @PostMapping
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> create(
            @Valid @RequestBody PurchaseDtos.PurchaseOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseOrderService.create(request));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> submit(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.submit(id));
    }

    /** Only the administrator may commit hotel funds. */
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.approve(id));
    }

    @PostMapping("/{id}/order")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> order(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.markOrdered(id));
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> receive(
            @PathVariable Long id, @Valid @RequestBody PurchaseDtos.ReceiveRequest request) {
        return ResponseEntity.ok(purchaseOrderService.receive(id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<PurchaseDtos.PurchaseOrderResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.cancel(id));
    }
}
