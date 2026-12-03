package com.staysphere.controller;

import com.staysphere.dto.BillingDtos;
import com.staysphere.dto.BookingDtos;
import com.staysphere.dto.GuestDtos;
import com.staysphere.service.GuestService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/guests")
@RequiredArgsConstructor
public class GuestController {

    private final GuestService guestService;

    @GetMapping
    public ResponseEntity<PageResponse<GuestDtos.GuestResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(guestService.search(search, active, pageable), d -> d));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GuestDtos.GuestResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(guestService.get(id));
    }

    @GetMapping("/{id}/profile")
    public ResponseEntity<GuestDtos.GuestDetailResponse> profile(@PathVariable Long id) {
        return ResponseEntity.ok(guestService.detail(id));
    }

    @PostMapping
    public ResponseEntity<GuestDtos.GuestResponse> create(@Valid @RequestBody GuestDtos.GuestRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guestService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<GuestDtos.GuestResponse> update(@PathVariable Long id,
                                                          @Valid @RequestBody GuestDtos.GuestRequest request) {
        return ResponseEntity.ok(guestService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        guestService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/bookings")
    public ResponseEntity<List<BookingDtos.BookingResponse>> bookings(@PathVariable Long id) {
        return ResponseEntity.ok(guestService.bookings(id));
    }

    @GetMapping("/{id}/bills")
    public ResponseEntity<List<BillingDtos.BillResponse>> bills(@PathVariable Long id) {
        return ResponseEntity.ok(guestService.bills(id));
    }
}
