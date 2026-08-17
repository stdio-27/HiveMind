package com.agenticsre.swarm.service;

import com.agenticsre.swarm.agent.RouterAgent;
import com.agenticsre.swarm.model.Alert;
import com.agenticsre.swarm.workflow.IncidentWorkflow;
import com.agenticsre.swarm.workflow.IncidentWorkflowState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private RouterAgent routerAgent;

    @Mock
    private IncidentWorkflow incidentWorkflow;

    private AlertService alertService;

    @BeforeEach
    void setUp() {
        alertService = new AlertService(routerAgent, incidentWorkflow);
        
        // Mock the workflow to return a valid state
        IncidentWorkflowState mockState = new IncidentWorkflowState();
        mockState.setProblemCategory("database");
        mockState.setProblemSubcategory("database_timeout");
        mockState.setRouterReasoning("Test classification");
        mockState.setWorkflowStatus("routed");
        
        lenient().when(incidentWorkflow.routerNode(any(IncidentWorkflowState.class))).thenReturn(mockState);
    }

    @Test
    void testProcessAlertWithFullDetails() {
        Alert inputAlert = Alert.builder()
                .id("test-001")
                .source("monitoring")
                .severity("high")
                .title("Database Down")
                .description("Primary database connection failed")
                .errorCode("DB_CONN_FAIL")
                .service("user-api")
                .host("db-server-01")
                .timestamp(LocalDateTime.now())
                .status(Alert.AlertStatus.RECEIVED)
                .metadata(new HashMap<>())
                .build();

        Alert processedAlert = alertService.processAlert(inputAlert);

        assertNotNull(processedAlert);
        assertEquals("test-001", processedAlert.getId());
        assertEquals("Database Down", processedAlert.getTitle());
        assertEquals(Alert.AlertStatus.CLASSIFIED, processedAlert.getStatus());
        assertNotNull(processedAlert.getMetadata().get("problemCategory"));
        assertEquals("database", processedAlert.getMetadata().get("problemCategory"));
    }

    @Test
    void testProcessAlertAutoGeneratesId() {
        Alert inputAlert = Alert.builder()
                .source("monitoring")
                .severity("critical")
                .title("Service Down")
                .description("API service not responding")
                .metadata(new HashMap<>())
                .build();

        Alert processedAlert = alertService.processAlert(inputAlert);

        assertNotNull(processedAlert);
        assertNotNull(processedAlert.getId());
        assertFalse(processedAlert.getId().isEmpty());
        assertEquals(Alert.AlertStatus.CLASSIFIED, processedAlert.getStatus());
        assertNotNull(processedAlert.getTimestamp());
    }

    @Test
    void testProcessAlertSetsDefaultStatus() {
        Alert inputAlert = Alert.builder()
                .id("test-002")
                .source("logs")
                .title("Error in logs")
                .metadata(new HashMap<>())
                .build();

        Alert processedAlert = alertService.processAlert(inputAlert);

        assertEquals(Alert.AlertStatus.CLASSIFIED, processedAlert.getStatus());
    }

    @Test
    void testProcessAlertSetsDefaultTimestamp() {
        Alert inputAlert = Alert.builder()
                .id("test-003")
                .source("metrics")
                .title("CPU High")
                .metadata(new HashMap<>())
                .build();

        Alert processedAlert = alertService.processAlert(inputAlert);

        assertNotNull(processedAlert.getTimestamp());
    }

    @Test
    void testGetAlert() {
        Alert inputAlert = Alert.builder()
                .id("test-retrieve")
                .source("test")
                .title("Test Alert")
                .metadata(new HashMap<>())
                .build();

        alertService.processAlert(inputAlert);
        Alert retrievedAlert = alertService.getAlert("test-retrieve");

        assertNotNull(retrievedAlert);
        assertEquals("test-retrieve", retrievedAlert.getId());
        assertEquals("Test Alert", retrievedAlert.getTitle());
    }

    @Test
    void testGetNonExistentAlert() {
        Alert retrievedAlert = alertService.getAlert("non-existent-id");
        assertNull(retrievedAlert);
    }

    @Test
    void testGetAllAlerts() {
        alertService.processAlert(Alert.builder().id("alert-1").title("Alert 1").metadata(new HashMap<>()).build());
        alertService.processAlert(Alert.builder().id("alert-2").title("Alert 2").metadata(new HashMap<>()).build());
        alertService.processAlert(Alert.builder().id("alert-3").title("Alert 3").metadata(new HashMap<>()).build());

        List<Alert> allAlerts = alertService.getAllAlerts();

        assertNotNull(allAlerts);
        assertEquals(3, allAlerts.size());
    }

    @Test
    void testGetAlertsByStatus() {
        alertService.processAlert(Alert.builder().id("alert-1").title("Alert 1").status(Alert.AlertStatus.CLASSIFIED).metadata(new HashMap<>()).build());
        alertService.processAlert(Alert.builder().id("alert-2").title("Alert 2").status(Alert.AlertStatus.PROCESSING).metadata(new HashMap<>()).build());
        alertService.processAlert(Alert.builder().id("alert-3").title("Alert 3").status(Alert.AlertStatus.CLASSIFIED).metadata(new HashMap<>()).build());

        // Since Router Agent changes status to CLASSIFIED, we need to update after processing
        alertService.updateAlertStatus("alert-2", Alert.AlertStatus.PROCESSING);

        List<Alert> classifiedAlerts = alertService.getAlertsByStatus(Alert.AlertStatus.CLASSIFIED);
        List<Alert> processingAlerts = alertService.getAlertsByStatus(Alert.AlertStatus.PROCESSING);

        assertEquals(2, classifiedAlerts.size());
        assertEquals(1, processingAlerts.size());
    }

    @Test
    void testUpdateAlertStatus() {
        Alert inputAlert = Alert.builder()
                .id("status-test")
                .title("Status Test")
                .status(Alert.AlertStatus.RECEIVED)
                .metadata(new HashMap<>())
                .build();

        alertService.processAlert(inputAlert);
        Alert updatedAlert = alertService.updateAlertStatus("status-test", Alert.AlertStatus.PROCESSING);

        assertNotNull(updatedAlert);
        assertEquals(Alert.AlertStatus.PROCESSING, updatedAlert.getStatus());
    }

    @Test
    void testUpdateAlertStatusNonExistent() {
        Alert updatedAlert = alertService.updateAlertStatus("non-existent", Alert.AlertStatus.PROCESSING);
        assertNull(updatedAlert);
    }

    @Test
    void testProcessAlertWithMetadata() {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("environment", "production");
        metadata.put("region", "us-west-2");
        metadata.put("cluster", "k8s-prod-1");

        Alert inputAlert = Alert.builder()
                .id("metadata-test")
                .title("Metadata Test")
                .metadata(metadata)
                .build();

        Alert processedAlert = alertService.processAlert(inputAlert);

        assertNotNull(processedAlert.getMetadata());
        assertTrue(processedAlert.getMetadata().size() >= 3);
        assertEquals("production", processedAlert.getMetadata().get("environment"));
    }
}
