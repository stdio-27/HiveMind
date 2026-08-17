package com.agenticsre.swarm.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AlertTest {

    @Test
    void testAlertBuilder() {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("environment", "production");
        metadata.put("region", "us-east-1");

        Alert alert = Alert.builder()
                .id("test-123")
                .source("monitoring-system")
                .severity("high")
                .title("Database Timeout")
                .description("Connection timeout to primary database")
                .errorCode("DB_TIMEOUT")
                .service("user-service")
                .host("server-01")
                .timestamp(LocalDateTime.now())
                .metadata(metadata)
                .status(Alert.AlertStatus.RECEIVED)
                .build();

        assertNotNull(alert);
        assertEquals("test-123", alert.getId());
        assertEquals("monitoring-system", alert.getSource());
        assertEquals("high", alert.getSeverity());
        assertEquals("Database Timeout", alert.getTitle());
        assertEquals("DB_TIMEOUT", alert.getErrorCode());
        assertEquals(Alert.AlertStatus.RECEIVED, alert.getStatus());
        assertEquals(2, alert.getMetadata().size());
    }

    @Test
    void testAlertNoArgsConstructor() {
        Alert alert = new Alert();
        assertNotNull(alert);
        assertNull(alert.getId());
        assertNull(alert.getStatus());
    }

    @Test
    void testAlertAllArgsConstructor() {
        Map<String, Object> metadata = new HashMap<>();
        Alert alert = new Alert(
                "test-456",
                "api-gateway",
                "critical",
                "Service Down",
                "API gateway not responding",
                "503",
                "api-gateway",
                "server-02",
                LocalDateTime.now(),
                metadata,
                Alert.AlertStatus.PROCESSING
        );

        assertEquals("test-456", alert.getId());
        assertEquals("api-gateway", alert.getSource());
        assertEquals(Alert.AlertStatus.PROCESSING, alert.getStatus());
    }

    @Test
    void testAlertStatusEnum() {
        assertEquals(12, Alert.AlertStatus.values().length);
        assertEquals(Alert.AlertStatus.RECEIVED, Alert.AlertStatus.valueOf("RECEIVED"));
        assertEquals(Alert.AlertStatus.PROCESSING, Alert.AlertStatus.valueOf("PROCESSING"));
        assertEquals(Alert.AlertStatus.CLASSIFIED, Alert.AlertStatus.valueOf("CLASSIFIED"));
        assertEquals(Alert.AlertStatus.INVESTIGATING, Alert.AlertStatus.valueOf("INVESTIGATING"));
        assertEquals(Alert.AlertStatus.DIAGNOSED, Alert.AlertStatus.valueOf("DIAGNOSED"));
        assertEquals(Alert.AlertStatus.REMEDIATION_PROPOSED, Alert.AlertStatus.valueOf("REMEDIATION_PROPOSED"));
        assertEquals(Alert.AlertStatus.GUARDRAILS_CHECKED, Alert.AlertStatus.valueOf("GUARDRAILS_CHECKED"));
        assertEquals(Alert.AlertStatus.PENDING_APPROVAL, Alert.AlertStatus.valueOf("PENDING_APPROVAL"));
        assertEquals(Alert.AlertStatus.APPROVED, Alert.AlertStatus.valueOf("APPROVED"));
        assertEquals(Alert.AlertStatus.REJECTED, Alert.AlertStatus.valueOf("REJECTED"));
        assertEquals(Alert.AlertStatus.COMPLETED, Alert.AlertStatus.valueOf("COMPLETED"));
        assertEquals(Alert.AlertStatus.FAILED, Alert.AlertStatus.valueOf("FAILED"));
    }

    @Test
    void testAlertSettersAndGetters() {
        Alert alert = new Alert();
        alert.setId("dynamic-id");
        alert.setSource("log-aggregator");
        alert.setSeverity("medium");
        alert.setTitle("High Memory Usage");
        alert.setDescription("Memory usage above 90%");
        alert.setErrorCode("MEM_HIGH");
        alert.setService("cache-service");
        alert.setHost("server-03");
        alert.setTimestamp(LocalDateTime.now());
        alert.setStatus(Alert.AlertStatus.CLASSIFIED);

        assertEquals("dynamic-id", alert.getId());
        assertEquals("log-aggregator", alert.getSource());
        assertEquals("medium", alert.getSeverity());
        assertEquals("High Memory Usage", alert.getTitle());
        assertEquals(Alert.AlertStatus.CLASSIFIED, alert.getStatus());
    }
}
