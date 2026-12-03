package com.staysphere.controller;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Liveness probe. Never touches the database, so it answers 200 even when the
 * Oracle instance is unreachable (used as the Render health check).
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final Environment environment;

    public HealthController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "StaySphere");
        body.put("mode", environment.acceptsProfiles(Profiles.of("demo")) ? "DEMO" : "PRODUCTION");
        return ResponseEntity.ok(body);
    }
}
