package com.agenticsre.swarm.workflow;

import com.agenticsre.swarm.model.Alert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class IncidentWorkflowStateTest {

    private Alert sampleAlert;
    private IncidentWorkflowState state;

    @BeforeEach
    void setUp() {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("environment", "production");
        metadata.put("region", "us-east-1");

        sampleAlert = Alert.builder()
                .id("alert-123")
                .title("Database Timeout")
                .description("Connection timeout to primary database")
                .errorCode("DB_TIMEOUT")
                .service("user-service")
                .host("server-01")
                .severity("high")
                .metadata(metadata)
                .build();

        state = IncidentWorkflowState.fromAlert(sampleAlert);
    }

    @Test
    void testFromAlert() {
        assertNotNull(state);
        assertEquals("alert-123", state.getAlertId());
        assertEquals("Database Timeout", state.getAlertTitle());
        assertEquals("DB_TIMEOUT", state.getErrorCode());
        assertEquals("user-service", state.getService());
        assertEquals("server-01", state.getHost());
        assertEquals("high", state.getSeverity());
        assertEquals("router", state.getCurrentAgent());
        assertEquals("in_progress", state.getWorkflowStatus());
        assertTrue(state.isRequiresApproval());
    }

    @Test
    void testFromAlertWithNullMetadata() {
        Alert alertWithoutMetadata = Alert.builder()
                .id("alert-456")
                .title("Simple Alert")
                .build();

        IncidentWorkflowState state = IncidentWorkflowState.fromAlert(alertWithoutMetadata);

        assertNotNull(state.getAlertMetadata());
        assertTrue(state.getAlertMetadata().isEmpty());
    }

    @Test
    void testDefaultConstructor() {
        IncidentWorkflowState newState = new IncidentWorkflowState();

        assertNotNull(newState.getSimilarIncidents());
        assertNotNull(newState.getRelevantRunbooks());
        assertNotNull(newState.getFixCommands());
        assertNotNull(newState.getSafetyViolations());
        assertNotNull(newState.getExecutionLog());
        assertNotNull(newState.getAlertMetadata());
        assertNotNull(newState.getDiagnosticMetrics());

        assertTrue(newState.getSimilarIncidents().isEmpty());
        assertTrue(newState.getRelevantRunbooks().isEmpty());
        assertTrue(newState.getFixCommands().isEmpty());
        assertTrue(newState.getSafetyViolations().isEmpty());
        assertTrue(newState.getExecutionLog().isEmpty());
    }

    @Test
    void testAddExecutionLog() {
        state.addExecutionLog("Router agent started");
        state.addExecutionLog("Problem classified as database issue");

        assertEquals(3, state.getExecutionLog().size()); // 1 from fromAlert + 2 added
        assertTrue(state.getExecutionLog().contains("Router agent started"));
        assertTrue(state.getExecutionLog().contains("Problem classified as database issue"));
    }

    @Test
    void testRouterAgentOutput() {
        state.setProblemCategory("database");
        state.setProblemSubcategory("timeout");
        state.setRouterReasoning("Error code DB_TIMEOUT indicates database connectivity issue");

        assertEquals("database", state.getProblemCategory());
        assertEquals("timeout", state.getProblemSubcategory());
        assertEquals("Error code DB_TIMEOUT indicates database connectivity issue", state.getRouterReasoning());
    }

    @Test
    void testInvestigatorAgentOutput() {
        IncidentWorkflowState.HistoricalIncident incident1 = new IncidentWorkflowState.HistoricalIncident(
                "inc-001", "DB Timeout", "Similar timeout issue", "Restarted connection pool", 0.95
        );
        IncidentWorkflowState.HistoricalIncident incident2 = new IncidentWorkflowState.HistoricalIncident(
                "inc-002", "Connection Fail", "Connection failure", "Checked network config", 0.87
        );

        state.getSimilarIncidents().add(incident1);
        state.getSimilarIncidents().add(incident2);
        state.setInvestigatorSummary("Found 2 similar incidents from past 6 months");
        state.getRelevantRunbooks().add("database-troubleshooting.md");
        state.getRelevantRunbooks().add("connection-pool-restart.md");

        assertEquals(2, state.getSimilarIncidents().size());
        assertEquals(0.95, state.getSimilarIncidents().get(0).getSimilarityScore());
        assertEquals("Found 2 similar incidents from past 6 months", state.getInvestigatorSummary());
        assertEquals(2, state.getRelevantRunbooks().size());
    }

    @Test
    void testDiagnosticAgentOutput() {
        state.setDiagnosis("Database connection pool exhausted");
        state.setRootCause("Too many concurrent connections");
        state.setDiagnosticReasoning("Connection pool at 100% capacity with 500 active connections");
        state.getDiagnosticMetrics().put("connection_pool_usage", "100%");
        state.getDiagnosticMetrics().put("active_connections", 500);

        assertEquals("Database connection pool exhausted", state.getDiagnosis());
        assertEquals("Too many concurrent connections", state.getRootCause());
        assertEquals(2, state.getDiagnosticMetrics().size());
        assertEquals(500, state.getDiagnosticMetrics().get("active_connections"));
    }

    @Test
    void testRemediationAgentOutput() {
        state.setProposedFix("Restart database connection pool");
        state.getFixCommands().add("systemctl restart db-connection-pool");
        state.getFixCommands().add("verify connection pool status");
        state.setRemediationReasoning("Connection pool restart will clear stuck connections");
        state.setRiskLevel("low");

        assertEquals("Restart database connection pool", state.getProposedFix());
        assertEquals(2, state.getFixCommands().size());
        assertEquals("low", state.getRiskLevel());
    }

    @Test
    void testGuardrailsAgentOutput() {
        state.setGuardrailsPassed(true);
        state.setGuardrailsReasoning("All commands are safe and within approved operational boundaries");

        assertTrue(state.isGuardrailsPassed());
        assertEquals("All commands are safe and within approved operational boundaries", state.getGuardrailsReasoning());
    }

    @Test
    void testGuardrailsAgentOutputWithViolations() {
        state.setGuardrailsPassed(false);
        state.getSafetyViolations().add("Command attempts to delete production data");
        state.getSafetyViolations().add("Command requires elevated privileges not approved");
        state.setGuardrailsReasoning("Proposed fix violates safety rules");

        assertFalse(state.isGuardrailsPassed());
        assertEquals(2, state.getSafetyViolations().size());
        assertTrue(state.getSafetyViolations().contains("Command attempts to delete production data"));
    }

    @Test
    void testApprovalTracking() {
        state.setApproved(true);
        state.setApprovedBy("john.doe");
        state.setApprovalTimestamp(new java.util.Date());

        assertTrue(state.isApproved());
        assertEquals("john.doe", state.getApprovedBy());
        assertNotNull(state.getApprovalTimestamp());
    }

    @Test
    void testWorkflowStatusTransitions() {
        assertEquals("in_progress", state.getWorkflowStatus());

        state.setWorkflowStatus("awaiting_approval");
        assertEquals("awaiting_approval", state.getWorkflowStatus());

        state.setWorkflowStatus("completed");
        assertEquals("completed", state.getWorkflowStatus());
    }

    @Test
    void testErrorHandling() {
        state.setWorkflowStatus("failed");
        state.setErrorMessage("LLM service unavailable during diagnosis");

        assertEquals("failed", state.getWorkflowStatus());
        assertEquals("LLM service unavailable during diagnosis", state.getErrorMessage());
    }

    @Test
    void testHistoricalIncidentNestedClass() {
        IncidentWorkflowState.HistoricalIncident incident = new IncidentWorkflowState.HistoricalIncident();
        incident.setIncidentId("inc-123");
        incident.setTitle("Memory Leak");
        incident.setDescription("Application memory usage increased continuously");
        incident.setResolution("Restarted application and applied memory patch");
        incident.setSimilarityScore(0.92);
        incident.setIncidentDate(new java.util.Date());

        assertEquals("inc-123", incident.getIncidentId());
        assertEquals("Memory Leak", incident.getTitle());
        assertEquals(0.92, incident.getSimilarityScore());
        assertNotNull(incident.getIncidentDate());
    }

    @Test
    void testHistoricalIncidentConstructor() {
        IncidentWorkflowState.HistoricalIncident incident = new IncidentWorkflowState.HistoricalIncident(
                "inc-456", "CPU Spike", "High CPU usage", "Scaled horizontally", 0.88
        );

        assertEquals("inc-456", incident.getIncidentId());
        assertEquals("CPU Spike", incident.getTitle());
        assertEquals("High CPU usage", incident.getDescription());
        assertEquals("Scaled horizontally", incident.getResolution());
        assertEquals(0.88, incident.getSimilarityScore());
    }
}
