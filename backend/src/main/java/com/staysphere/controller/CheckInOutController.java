package com.staysphere.controller;

import com.staysphere.dto.BillingDtos;
import com.staysphere.enums.CheckInStatus;
import com.staysphere.service.CheckInOutService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CheckInOutController {

    private final CheckInOutService checkInOutService;

    @PostMapping("/check-ins")
    public ResponseEntity<BillingDtos.CheckInResponse> checkIn(
            @Valid @RequestBody BillingDtos.CheckInRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(checkInOutService.checkIn(request));
    }

    @GetMapping("/check-ins")
    public ResponseEntity<PageResponse<BillingDtos.CheckInResponse>> listCheckIns(
            @RequestParam(required = false) CheckInStatus status, Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(checkInOutService.listCheckIns(status, pageable), d -> d));
    }

    @PostMapping("/check-outs")
    public ResponseEntity<BillingDtos.CheckOutResponse> checkOut(
            @Valid @RequestBody BillingDtos.CheckOutRequest request) {
        return ResponseEntity.ok(checkInOutService.checkOut(request));
    }

    @GetMapping("/check-outs")
    public ResponseEntity<List<BillingDtos.CheckInResponse>> listCheckOuts() {
        return ResponseEntity.ok(checkInOutService.listCheckOuts());
    }
}
