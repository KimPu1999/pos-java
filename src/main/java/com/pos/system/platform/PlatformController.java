package com.pos.system.platform;

import com.pos.system.common.api.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;
import org.slf4j.MDC;
import com.pos.system.common.api.RequestIdFilter;

@RestController
@RequestMapping("/api/v1")
public class PlatformController {
    private final HealthEndpoint healthEndpoint;
    private final String version;
    public PlatformController(HealthEndpoint healthEndpoint, @Value("${app.version:0.1.0}") String version) { this.healthEndpoint = healthEndpoint; this.version = version; }
    @GetMapping("/health") public ResponseEntity<ApiResponse<Map<String, String>>> health() {
        String status = healthEndpoint.health().getStatus().getCode();
        return ResponseEntity.ok(ApiResponse.of(Map.of("status", status.equals("UP") ? "UP" : "DEGRADED"), MDC.get(RequestIdFilter.MDC_KEY)));
    }
    @GetMapping("/version") public ApiResponse<Map<String, String>> version() { return ApiResponse.of(Map.of("version", version), MDC.get(RequestIdFilter.MDC_KEY)); }
}
