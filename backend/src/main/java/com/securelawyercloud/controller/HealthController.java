package com.securelawyercloud.controller;

import com.securelawyercloud.dto.HealthResponse;
import com.securelawyercloud.service.DatabaseHealthService;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final DatabaseHealthService databaseHealthService;

    public HealthController(DatabaseHealthService databaseHealthService) {
        this.databaseHealthService = databaseHealthService;
    }

    @GetMapping("/api/health")
    public ResponseEntity<HealthResponse> health() {
        try {
            if (databaseHealthService.isAvailable()) {
                return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .body(new HealthResponse("UP", "Secure Lawyer Cloud Backend is running"));
            }
        } catch (DataAccessException ignored) {
            // Never return connection details or credentials to the browser.
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .cacheControl(CacheControl.noStore())
            .body(new HealthResponse("DOWN", "Database connection is unavailable"));
    }
}
