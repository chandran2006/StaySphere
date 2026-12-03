package com.staysphere.controller;

import com.staysphere.dto.ReportDtos;
import com.staysphere.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/occupancy")
    public ResponseEntity<ReportDtos.OccupancyReport> occupancy(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.occupancy(from, to));
    }

    @GetMapping("/revenue")
    public ResponseEntity<ReportDtos.RevenueReport> revenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.revenue(from, to));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ReportDtos.BookingReport> bookings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.bookings(from, to));
    }

    @GetMapping("/inventory")
    public ResponseEntity<ReportDtos.InventoryReport> inventory() {
        return ResponseEntity.ok(reportService.inventory());
    }

    @GetMapping("/housekeeping")
    public ResponseEntity<ReportDtos.HousekeepingReport> housekeeping(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(reportService.housekeeping(from, to));
    }

    @GetMapping("/vendors")
    public ResponseEntity<ReportDtos.VendorReport> vendors() {
        return ResponseEntity.ok(reportService.vendors());
    }
}
