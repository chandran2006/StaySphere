package com.staysphere.controller;

import com.staysphere.dto.DashboardDtos;
import com.staysphere.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    public ResponseEntity<DashboardDtos.AdminDashboard> admin() {
        return ResponseEntity.ok(dashboardService.admin());
    }

    @GetMapping("/reception")
    public ResponseEntity<DashboardDtos.ReceptionDashboard> reception() {
        return ResponseEntity.ok(dashboardService.reception());
    }

    @GetMapping("/housekeeping")
    public ResponseEntity<DashboardDtos.HousekeepingDashboard> housekeeping() {
        return ResponseEntity.ok(dashboardService.housekeeping());
    }

    @GetMapping("/purchase")
    public ResponseEntity<DashboardDtos.PurchaseDashboard> purchase() {
        return ResponseEntity.ok(dashboardService.purchase());
    }
}
