package com.agenticsre.swarm.service;

import com.agenticsre.swarm.agent.RouterAgent;
import com.agenticsre.swarm.model.Alert;
import com.agenticsre.swarm.workflow.IncidentWorkflow;
import com.agenticsre.swarm.workflow.IncidentWorkflowState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class AlertService {
    
    private final Map<String, Alert> alertStore = new ConcurrentHashMap<>();
    private final Map<String, IncidentWorkflowState> workflowStateStore = new ConcurrentHashMap<>();
    private final RouterAgent routerAgent;
    private final IncidentWorkflow incidentWorkflow;
    
    public Alert processAlert(Alert alert) {
        log.info("Processing alert: {}", alert.getId());
        
        // Set initial status and timestamp if not provided
        if (alert.getStatus() == null) {
            alert.setStatus(Alert.AlertStatus.RECEIVED);
        }
        if (alert.getTimestamp() == null) {
            alert.setTimestamp(LocalDateTime.now());
        }
        if (alert.getId() == null || alert.getId().isEmpty()) {
            alert.setId(UUID.randomUUID().toString());
        }
        
        // Store the alert
        alertStore.put(alert.getId(), alert);
        
        log.info("Alert stored with ID: {} and status: {}", alert.getId(), alert.getStatus());
        
        // Trigger the Router Agent workflow
        try {
            IncidentWorkflowState workflowState = IncidentWorkflowState.fromAlert(alert);
            
            // Execute Router Agent node
            workflowState = incidentWorkflow.routerNode(workflowState);
            
            // Execute Investigator Agent node if routing succeeded
            if ("routed".equals(workflowState.getWorkflowStatus())) {
                workflowState = incidentWorkflow.investigatorNode(workflowState);
            }
            
            // Store the workflow state
            workflowStateStore.put(alert.getId(), workflowState);
            
            // Initialize metadata if null
            if (alert.getMetadata() == null) {
                alert.setMetadata(new HashMap<>());
            }
            
            // Update alert metadata with classification results
            alert.getMetadata().put("problemCategory", workflowState.getProblemCategory());
            alert.getMetadata().put("problemSubcategory", workflowState.getProblemSubcategory());
            alert.getMetadata().put("routerReasoning", workflowState.getRouterReasoning());
            alert.getMetadata().put("workflowStatus", workflowState.getWorkflowStatus());
            
            // Update alert metadata with investigation results
            if (workflowState.getInvestigatorSummary() != null) {
                alert.getMetadata().put("investigatorSummary", workflowState.getInvestigatorSummary());
            }
            if (workflowState.getSimilarIncidents() != null && !workflowState.getSimilarIncidents().isEmpty()) {
                alert.getMetadata().put("similarIncidentsCount", workflowState.getSimilarIncidents().size());
            }
            if (workflowState.getRelevantRunbooks() != null && !workflowState.getRelevantRunbooks().isEmpty()) {
                alert.getMetadata().put("relevantRunbooks", workflowState.getRelevantRunbooks());
            }
            
            // Update alert status based on workflow status
            if ("routed".equals(workflowState.getWorkflowStatus())) {
                alert.setStatus(Alert.AlertStatus.CLASSIFIED);
            } else if ("investigated".equals(workflowState.getWorkflowStatus())) {
                alert.setStatus(Alert.AlertStatus.INVESTIGATING);
            } else if ("failed".equals(workflowState.getWorkflowStatus())) {
                alert.setStatus(Alert.AlertStatus.FAILED);
            }
            
            log.info("Workflow completed for alert: {} - Category: {}, Subcategory: {}, Status: {}", 
                    alert.getId(), workflowState.getProblemCategory(), workflowState.getProblemSubcategory(), 
                    workflowState.getWorkflowStatus());
            
        } catch (Exception e) {
            log.error("Failed to execute Router Agent workflow for alert: {}", alert.getId(), e);
            alert.setStatus(Alert.AlertStatus.FAILED);
            if (alert.getMetadata() == null) {
                alert.setMetadata(new HashMap<>());
            }
            alert.getMetadata().put("workflowError", e.getMessage());
        }
        
        return alert;
    }
    
    public Alert getAlert(String id) {
        return alertStore.get(id);
    }
    
    public IncidentWorkflowState getWorkflowState(String alertId) {
        return workflowStateStore.get(alertId);
    }
    
    public List<Alert> getAllAlerts() {
        return new ArrayList<>(alertStore.values());
    }
    
    public List<Alert> getAlertsByStatus(Alert.AlertStatus status) {
        return alertStore.values().stream()
                .filter(alert -> alert.getStatus() == status)
                .toList();
    }
    
    public Alert updateAlertStatus(String id, Alert.AlertStatus status) {
        Alert alert = alertStore.get(id);
        if (alert != null) {
            alert.setStatus(status);
            log.info("Alert {} status updated to: {}", id, status);
        }
        return alert;
    }
}
