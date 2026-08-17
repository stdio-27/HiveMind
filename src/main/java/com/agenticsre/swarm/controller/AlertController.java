package com.agenticsre.swarm.controller;

import com.agenticsre.swarm.model.Alert;
import com.agenticsre.swarm.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@Slf4j
public class AlertController {
    
    private final AlertService alertService;
    
    @PostMapping
    public ResponseEntity<Alert> receiveAlert(@RequestBody Alert alert) {
        log.info("Received alert: {} - {}", alert.getTitle(), alert.getDescription());
        Alert processedAlert = alertService.processAlert(alert);
        return ResponseEntity.ok(processedAlert);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Alert> getAlert(@PathVariable String id) {
        Alert alert = alertService.getAlert(id);
        return ResponseEntity.ok(alert);
    }
    
    @GetMapping
    public ResponseEntity<List<Alert>> getAllAlerts() {
        List<Alert> alerts = alertService.getAllAlerts();
        return ResponseEntity.ok(alerts);
    }
    
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Alert>> getAlertsByStatus(@PathVariable Alert.AlertStatus status) {
        List<Alert> alerts = alertService.getAlertsByStatus(status);
        return ResponseEntity.ok(alerts);
    }
}
