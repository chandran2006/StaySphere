package com.staysphere.controller;

import com.staysphere.dto.BookingDtos;
import com.staysphere.enums.BookingStatus;
import com.staysphere.service.BookingService;
import com.staysphere.util.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @GetMapping
    public ResponseEntity<PageResponse<BookingDtos.BookingResponse>> list(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long guestId,
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String search,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.of(
                bookingService.search(status, guestId, roomId, from, to, search, pageable), d -> d));
    }

    @GetMapping("/calendar")
    public ResponseEntity<List<BookingDtos.BookingResponse>> calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(bookingService.calendar(from, to));
    }

    @GetMapping("/quote")
    public ResponseEntity<BookingDtos.TariffQuote> quote(
            @RequestParam Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut) {
        return ResponseEntity.ok(bookingService.quote(roomId, checkIn, checkOut));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDtos.BookingResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.get(id));
    }

    @PostMapping
    public ResponseEntity<BookingDtos.BookingResponse> create(
            @Valid @RequestBody BookingDtos.BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookingDtos.BookingResponse> modify(
            @PathVariable Long id, @Valid @RequestBody BookingDtos.BookingModifyRequest request) {
        return ResponseEntity.ok(bookingService.modify(id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BookingDtos.BookingResponse> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) BookingDtos.CancelRequest request) {
        return ResponseEntity.ok(bookingService.cancel(id, request == null ? null : request.reason()));
    }
}
