package com.staysphere.controller;

import org.bson.Document;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Liveness probe.
 *
 * <p>In the MongoDB profile it first sends a {@code ping} through the configured
 * client, so the database is only reported as UP when it is really reachable.
 * Demo mode never touches a database and reports {@code database: NONE}.</p>
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final Environment environment;
    private final ObjectProvider<MongoTemplate> mongoTemplate;

    public HealthController(Environment environment, ObjectProvider<MongoTemplate> mongoTemplate) {
        this.environment = environment;
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        if (environment.acceptsProfiles(Profiles.of("demo"))) {
            return ResponseEntity.ok(body("UP", "NONE"));
        }

        Map<String, Object> up = body("UP", "MongoDB");
        try {
            MongoTemplate template = mongoTemplate.getIfAvailable();
            if (template == null) {
                throw new IllegalStateException("MongoDB is not configured");
            }
            template.getDb().runCommand(new Document("ping", 1));
            return ResponseEntity.ok(up);
        } catch (RuntimeException ex) {
            Map<String, Object> down = body("DOWN", "MongoDB");
            down.put("error", "MongoDB is unreachable");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(down);
        }
    }

    private static Map<String, Object> body(String status, String database) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("application", "StaySphere");
        body.put("database", database);
        return body;
    }
}
