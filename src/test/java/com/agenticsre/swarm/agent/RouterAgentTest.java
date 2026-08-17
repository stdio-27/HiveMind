package com.agenticsre.swarm.agent;

import com.agenticsre.swarm.workflow.IncidentWorkflowState;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RouterAgentTest {

    @Mock
    private GoogleAiGeminiChatModel chatLanguageModel;

    @InjectMocks
    private RouterAgent routerAgent;

    private IncidentWorkflowState state;

    @BeforeEach
    void setUp() {
        state = new IncidentWorkflowState();
        state.setAlertId("test-alert-001");
        state.setAlertTitle("Database Connection Timeout");
        state.setAlertDescription("Failed to connect to database after 30 seconds");
        state.setErrorCode("DB_TIMEOUT");
        state.setService("user-service");
        state.setSeverity("high");
    }

    @Test
    void testClassifyWithSuccessfulLLMResponse() {
        // Mock successful LLM response
        String mockResponse = """
            {
                "category": "database",
                "subcategory": "database_timeout",
                "reasoning": "Database connection timeout detected"
            }
            """;
        
        when(chatLanguageModel.chat(anyString())).thenReturn(mockResponse);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify results
        assertEquals("database", result.getProblemCategory());
        assertEquals("database_timeout", result.getProblemSubcategory());
        assertEquals("Database connection timeout detected", result.getRouterReasoning());
        assertEquals("investigator", result.getCurrentAgent());
        assertEquals("routed", result.getWorkflowStatus());
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testClassifyWithLLMFailureFallsBackToRules() {
        // Mock LLM failure
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify fallback to rule-based classification
        assertEquals("database", result.getProblemCategory());
        assertEquals("database_timeout", result.getProblemSubcategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
        assertEquals("investigator", result.getCurrentAgent());
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testClassifyWithEmptyLLMResponseFallsBackToRules() {
        // Mock empty LLM response
        when(chatLanguageModel.chat(anyString())).thenReturn("");

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify fallback to rule-based classification
        assertEquals("database", result.getProblemCategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testClassifyWithInvalidLLMResponseFallsBackToRules() {
        // Mock invalid JSON response
        when(chatLanguageModel.chat(anyString())).thenReturn("invalid json response");

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify fallback to rule-based classification
        assertEquals("database", result.getProblemCategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testRuleBasedClassificationForNetworkIssue() {
        // Set up network-related alert
        state.setAlertTitle("DNS Resolution Failed");
        state.setAlertDescription("Cannot resolve hostname api.example.com");
        state.setErrorCode("DNS_ERROR");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify network classification
        assertEquals("network", result.getProblemCategory());
        assertEquals("network_dns_failure", result.getProblemSubcategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
    }

    @Test
    void testRuleBasedClassificationForApplicationIssue() {
        // Set up application-related alert
        state.setAlertTitle("Null Pointer Exception");
        state.setAlertDescription("NullPointerException at UserService.getUserById");
        state.setErrorCode("NPE");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify application classification
        assertEquals("application", result.getProblemCategory());
        assertEquals("application_null_pointer", result.getProblemSubcategory());
    }

    @Test
    void testRuleBasedClassificationForInfrastructureIssue() {
        // Set up infrastructure-related alert
        state.setAlertTitle("High CPU Usage");
        state.setAlertDescription("CPU utilization at 95% for 5 minutes");
        state.setErrorCode("CPU_HIGH");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify infrastructure classification
        assertEquals("infrastructure", result.getProblemCategory());
        assertEquals("infrastructure_cpu_high", result.getProblemSubcategory());
    }

    @Test
    void testRuleBasedClassificationForSecurityIssue() {
        // Set up security-related alert
        state.setAlertTitle("Authentication Failed");
        state.setAlertDescription("Invalid credentials provided for user admin");
        state.setErrorCode("AUTH_FAILURE");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify security classification
        assertEquals("security", result.getProblemCategory());
        assertEquals("security_auth_failure", result.getProblemSubcategory());
    }

    @Test
    void testRuleBasedClassificationForExternalIssue() {
        // Set up external-related alert
        state.setAlertTitle("External API Down");
        state.setAlertDescription("Third-party payment service unavailable");
        state.setErrorCode("EXTERNAL_API_ERROR");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify external classification
        assertEquals("external", result.getProblemCategory());
        assertEquals("external_api_failure", result.getProblemSubcategory());
    }

    @Test
    void testRuleBasedClassificationForUnknownIssue() {
        // Set up unknown alert
        state.setAlertTitle("Unknown Error");
        state.setAlertDescription("Something went wrong");
        state.setErrorCode("UNKNOWN_ERROR");

        // Mock LLM failure to trigger fallback
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify unknown classification
        assertEquals("unknown", result.getProblemCategory());
        assertEquals("unknown", result.getProblemSubcategory());
        assertTrue(result.getRouterReasoning().contains("No matching patterns found"));
    }

    @Test
    void testClassifyWithInvalidState() {
        // Create invalid state (missing alert ID)
        IncidentWorkflowState invalidState = new IncidentWorkflowState();
        invalidState.setAlertTitle("Test Alert");

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(invalidState);

        // Verify failure handling
        assertEquals("unknown", result.getProblemCategory());
        assertEquals("unknown", result.getProblemSubcategory());
        assertEquals("failed", result.getWorkflowStatus());
        assertTrue(result.getErrorMessage().contains("Invalid state data"));
        
        verify(chatLanguageModel, never()).chat(anyString());
    }

    @Test
    void testClassifyWithMissingTitleAndDescription() {
        // Create state with missing title and description
        IncidentWorkflowState invalidState = new IncidentWorkflowState();
        invalidState.setAlertId("test-alert-002");
        invalidState.setErrorCode("ERROR");

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(invalidState);

        // Verify failure handling
        assertEquals("unknown", result.getProblemCategory());
        assertEquals("unknown", result.getProblemSubcategory());
        assertEquals("failed", result.getWorkflowStatus());
        
        verify(chatLanguageModel, never()).chat(anyString());
    }

    @Test
    void testClassifyWithLLMException() {
        // Mock LLM exception
        when(chatLanguageModel.chat(anyString())).thenThrow(new RuntimeException("LLM API Error"));

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify fallback to rule-based classification
        assertEquals("database", result.getProblemCategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testLLMResponseWithUnknownCategoryFallsBackToRules() {
        // Mock LLM response with unknown category
        String mockResponse = """
            {
                "category": "unknown",
                "subcategory": "unknown",
                "reasoning": "Could not classify"
            }
            """;
        
        when(chatLanguageModel.chat(anyString())).thenReturn(mockResponse);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify fallback to rule-based classification
        assertEquals("database", result.getProblemCategory());
        assertTrue(result.getRouterReasoning().contains("Rule-based classification"));
        
        verify(chatLanguageModel, times(1)).chat(anyString());
    }

    @Test
    void testExecutionLogging() {
        // Mock successful LLM response
        String mockResponse = """
            {
                "category": "database",
                "subcategory": "database_timeout",
                "reasoning": "Database connection timeout detected"
            }
            """;
        
        when(chatLanguageModel.chat(anyString())).thenReturn(mockResponse);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify execution log was updated
        assertNotNull(result.getExecutionLog());
        assertFalse(result.getExecutionLog().isEmpty());
        assertTrue(result.getExecutionLog().stream().anyMatch(log -> log.contains("Router Agent classified as")));
    }

    @Test
    void testStateUpdateWithLLMClassification() {
        // Mock successful LLM response
        String mockResponse = """
            {
                "category": "network",
                "subcategory": "network_latency",
                "reasoning": "High network latency detected"
            }
            """;
        
        when(chatLanguageModel.chat(anyString())).thenReturn(mockResponse);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify all state fields are updated
        assertEquals("network", result.getProblemCategory());
        assertEquals("network_latency", result.getProblemSubcategory());
        assertEquals("High network latency detected", result.getRouterReasoning());
        assertEquals("investigator", result.getCurrentAgent());
        assertEquals("routed", result.getWorkflowStatus());
        assertNull(result.getErrorMessage());
    }

    @Test
    void testRuleBasedSubcategoryDetection() {
        // Test specific subcategory detection
        state.setAlertTitle("Database Deadlock");
        state.setAlertDescription("Transaction deadlock detected in order service");
        state.setErrorCode("DEADLOCK");

        // Mock LLM failure
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify specific subcategory
        assertEquals("database", result.getProblemCategory());
        assertEquals("database_deadlock", result.getProblemSubcategory());
    }

    @Test
    void testCaseInsensitivePatternMatching() {
        // Test case-insensitive pattern matching
        state.setAlertTitle("DATABASE CONNECTION FAILED");
        state.setAlertDescription("SQL SERVER UNREACHABLE");
        state.setErrorCode("DB_ERROR");

        // Mock LLM failure
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify classification works with uppercase
        assertEquals("database", result.getProblemCategory());
    }

    @Test
    void testErrorCodePatternMatching() {
        // Test error code pattern matching
        state.setAlertTitle("System Error");
        state.setAlertDescription("General error occurred");
        state.setErrorCode("SQL_EXCEPTION");

        // Mock LLM failure
        when(chatLanguageModel.chat(anyString())).thenReturn(null);

        // Execute classification
        IncidentWorkflowState result = routerAgent.classify(state);

        // Verify classification based on error code
        assertEquals("database", result.getProblemCategory());
    }
}
