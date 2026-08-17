package com.agenticsre.swarm.controller;

import com.agenticsre.swarm.model.Alert;
import com.agenticsre.swarm.service.AlertService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertControllerTest {

    @Mock
    private AlertService alertService;

    @InjectMocks
    private AlertController alertController;

    private Alert sampleAlert;

    @BeforeEach
    void setUp() {
        sampleAlert = Alert.builder()
                .id("test-001")
                .source("monitoring")
                .severity("high")
                .title("Database Timeout")
                .description("Connection timeout to primary database")
                .errorCode("DB_TIMEOUT")
                .service("user-service")
                .host("server-01")
                .timestamp(LocalDateTime.now())
                .status(Alert.AlertStatus.RECEIVED)
                .build();
    }

    @Test
    void testReceiveAlert() {
        when(alertService.processAlert(any(Alert.class))).thenReturn(sampleAlert);

        ResponseEntity<Alert> response = alertController.receiveAlert(sampleAlert);

        assertEquals(ResponseEntity.ok(sampleAlert), response);
        assertEquals("test-001", response.getBody().getId());
        assertEquals("Database Timeout", response.getBody().getTitle());
    }

    @Test
    void testGetAlert() {
        when(alertService.getAlert("test-001")).thenReturn(sampleAlert);

        ResponseEntity<Alert> response = alertController.getAlert("test-001");

        assertEquals(ResponseEntity.ok(sampleAlert), response);
        assertEquals("test-001", response.getBody().getId());
    }

    @Test
    void testGetAllAlerts() {
        Alert alert2 = Alert.builder()
                .id("test-002")
                .title("CPU High")
                .status(Alert.AlertStatus.PROCESSING)
                .build();

        List<Alert> alerts = Arrays.asList(sampleAlert, alert2);
        when(alertService.getAllAlerts()).thenReturn(alerts);

        ResponseEntity<List<Alert>> response = alertController.getAllAlerts();

        assertEquals(ResponseEntity.ok(alerts), response);
        assertEquals(2, response.getBody().size());
    }

    @Test
    void testGetAlertsByStatus() {
        Alert alert1 = Alert.builder()
                .id("alert-1")
                .title("Alert 1")
                .status(Alert.AlertStatus.RECEIVED)
                .build();

        Alert alert2 = Alert.builder()
                .id("alert-2")
                .title("Alert 2")
                .status(Alert.AlertStatus.RECEIVED)
                .build();

        List<Alert> receivedAlerts = Arrays.asList(alert1, alert2);
        when(alertService.getAlertsByStatus(Alert.AlertStatus.RECEIVED)).thenReturn(receivedAlerts);

        ResponseEntity<List<Alert>> response = alertController.getAlertsByStatus(Alert.AlertStatus.RECEIVED);

        assertEquals(ResponseEntity.ok(receivedAlerts), response);
        assertEquals(2, response.getBody().size());
    }
}
