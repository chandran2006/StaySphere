package com.staysphere.controller;

import com.staysphere.dto.BillingDtos;
import com.staysphere.enums.PaymentStatus;
import com.staysphere.service.BillingService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillingService billingService;

    @GetMapping
    public ResponseEntity<PageResponse<BillingDtos.BillResponse>> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(billingService.search(status, search, pageable), d -> d));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BillingDtos.BillResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.get(id));
    }

    @PostMapping
    public ResponseEntity<BillingDtos.BillResponse> create(
            @Valid @RequestBody BillingDtos.CreateBillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.create(request));
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<BillingDtos.InvoiceResponse> invoice(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.invoice(id));
    }

    @GetMapping("/{id}/payments")
    public ResponseEntity<List<BillingDtos.PaymentResponse>> payments(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.payments(id));
    }

    @PostMapping("/{id}/payments")
    public ResponseEntity<BillingDtos.PaymentResponse> addPayment(
            @PathVariable Long id, @Valid @RequestBody BillingDtos.PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.addPayment(id, request));
    }
}
