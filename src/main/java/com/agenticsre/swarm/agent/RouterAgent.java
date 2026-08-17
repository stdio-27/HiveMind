package com.agenticsre.swarm.agent;

import com.agenticsre.swarm.workflow.IncidentWorkflowState;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.regex.Pattern;

@Service
@Slf4j
@RequiredArgsConstructor
public class RouterAgent {

    private final GoogleAiGeminiChatModel chatLanguageModel;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String CLASSIFICATION_PROMPT = """
            You are an incident classification expert. Analyze the following alert and classify it into a problem category and subcategory.
            
            Alert Details:
            - Title: %s
            - Description: %s
            - Error Code: %s
            - Service: %s
            - Severity: %s
            
            Available Categories:
            - database: database_timeout, database_connection_fail, database_query_error, database_deadlock, database_performance
            - network: network_dns_failure, network_firewall_block, network_latency, network_packet_loss, network_connection_refused
            - application: application_null_pointer, application_out_of_memory, application_logic_error, application_exception, application_timeout
            - infrastructure: infrastructure_cpu_high, infrastructure_memory_exhausted, infrastructure_disk_full, infrastructure_server_down, infrastructure_resource_limit
            - security: security_auth_failure, security_authorization_error, security_attack, security_certificate_error
            - external: external_api_failure, external_service_down, external_rate_limit
            
            Return a JSON response with this exact format:
            {
                "category": "category_name",
                "subcategory": "subcategory_name",
                "reasoning": "brief explanation of classification"
            }
            
            Choose the most specific category and subcategory that best describes the issue.
            """;

    /**
     * Classify an alert into problem category and subcategory
     * 
     * @param state The incident workflow state containing alert data
     * @return Updated state with classification results
     */
    public IncidentWorkflowState classify(IncidentWorkflowState state) {
        log.info("Router Agent starting classification for alert: {}", state.getAlertId());
        
        try {
            if (!validateState(state)) {
                log.warn("State validation failed for alert: {}", state.getAlertId());
                return handleClassificationFailure(state, "Invalid state data");
            }

            // Try LLM classification first
            IncidentWorkflowState llmResult = classifyWithLLM(state);
            if (llmResult != null && !isUnknownClassification(llmResult)) {
                log.info("LLM classification successful for alert: {}", state.getAlertId());
                return llmResult;
            }

            // Fallback to rule-based classification
            log.warn("LLM classification failed or returned unknown, falling back to rule-based classification for alert: {}", state.getAlertId());
            return classifyWithRules(state);
            
        } catch (Exception e) {
            log.error("Router Agent failed to classify alert: {}", state.getAlertId(), e);
            return handleClassificationFailure(state, "LLM classification error: " + e.getMessage());
        }
    }

    /**
     * Classify using LLM
     */
    private IncidentWorkflowState classifyWithLLM(IncidentWorkflowState state) {
        try {
            // Build prompt with alert data
            String prompt = String.format(CLASSIFICATION_PROMPT,
                    state.getAlertTitle() != null ? state.getAlertTitle() : "N/A",
                    state.getAlertDescription() != null ? state.getAlertDescription() : "N/A",
                    state.getErrorCode() != null ? state.getErrorCode() : "N/A",
                    state.getService() != null ? state.getService() : "N/A",
                    state.getSeverity() != null ? state.getSeverity() : "N/A"
            );

            log.debug("Sending classification prompt to LLM for alert: {}", state.getAlertId());

            // Call LLM using chat() method
            String llmResponse = chatLanguageModel.chat(prompt);
            
            if (llmResponse == null || llmResponse.isEmpty()) {
                log.warn("Empty response from LLM for alert: {}", state.getAlertId());
                return null;
            }

            log.debug("LLM response for alert {}: {}", state.getAlertId(), llmResponse);

            // Parse JSON response
            Map<String, Object> classification = parseClassificationResponse(llmResponse);
            
            if (classification == null) {
                log.warn("Failed to parse LLM response for alert: {}", state.getAlertId());
                return null;
            }

            // Map to enums and update state
            String category = (String) classification.get("category");
            String subcategory = (String) classification.get("subcategory");
            String reasoning = (String) classification.get("reasoning");

            state.setProblemCategory(mapToCategory(category));
            state.setProblemSubcategory(mapToSubcategory(subcategory));
            state.setRouterReasoning(reasoning != null ? reasoning : "LLM classification");
            state.setCurrentAgent("investigator");
            state.setWorkflowStatus("routed");
            state.addExecutionLog("Router Agent classified as: " + category + "/" + subcategory);

            log.info("Router Agent completed classification for alert: {} - Category: {}, Subcategory: {}", 
                    state.getAlertId(), state.getProblemCategory(), state.getProblemSubcategory());
            
            return state;
            
        } catch (Exception e) {
            log.error("LLM classification failed for alert: {}", state.getAlertId(), e);
            return null;
        }
    }

    /**
     * Classify using rule-based fallback
     */
    private IncidentWorkflowState classifyWithRules(IncidentWorkflowState state) {
        log.info("Applying rule-based classification for alert: {}", state.getAlertId());
        
        String textToAnalyze = getTextToAnalyze(state);
        ClassificationResult result = applyRules(textToAnalyze, state.getErrorCode());
        
        state.setProblemCategory(result.category.getCode());
        state.setProblemSubcategory(result.subcategory.getCode());
        state.setRouterReasoning("Rule-based classification: " + result.reasoning);
        state.setCurrentAgent("investigator");
        state.setWorkflowStatus("routed");
        state.addExecutionLog("Router Agent classified using rules as: " + result.category.getCode() + "/" + result.subcategory.getCode());
        
        log.info("Rule-based classification completed for alert: {} - Category: {}, Subcategory: {}", 
                state.getAlertId(), state.getProblemCategory(), state.getProblemSubcategory());
        
        return state;
    }

    /**
     * Get text to analyze from state
     */
    private String getTextToAnalyze(IncidentWorkflowState state) {
        StringBuilder sb = new StringBuilder();
        if (state.getAlertTitle() != null) sb.append(state.getAlertTitle()).append(" ");
        if (state.getAlertDescription() != null) sb.append(state.getAlertDescription()).append(" ");
        if (state.getErrorCode() != null) sb.append(state.getErrorCode()).append(" ");
        if (state.getService() != null) sb.append(state.getService()).append(" ");
        return sb.toString().toLowerCase();
    }

    /**
     * Apply classification rules
     */
    private ClassificationResult applyRules(String text, String errorCode) {
        // Database rules
        if (matchesAny(text, errorCode, DATABASE_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.DATABASE, 
                getDatabaseSubcategory(text, errorCode), 
                "Matched database patterns");
        }
        
        // Network rules
        if (matchesAny(text, errorCode, NETWORK_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.NETWORK, 
                getNetworkSubcategory(text, errorCode), 
                "Matched network patterns");
        }
        
        // Application rules
        if (matchesAny(text, errorCode, APPLICATION_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.APPLICATION, 
                getApplicationSubcategory(text, errorCode), 
                "Matched application patterns");
        }
        
        // Infrastructure rules
        if (matchesAny(text, errorCode, INFRASTRUCTURE_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.INFRASTRUCTURE, 
                getInfrastructureSubcategory(text, errorCode), 
                "Matched infrastructure patterns");
        }
        
        // Security rules
        if (matchesAny(text, errorCode, SECURITY_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.SECURITY, 
                getSecuritySubcategory(text, errorCode), 
                "Matched security patterns");
        }
        
        // External rules
        if (matchesAny(text, errorCode, EXTERNAL_PATTERNS)) {
            return new ClassificationResult(ProblemCategory.EXTERNAL, 
                ProblemSubcategory.EXTERNAL_API_FAILURE, 
                "Matched external patterns");
        }
        
        // Default to unknown
        return new ClassificationResult(ProblemCategory.UNKNOWN, 
            ProblemSubcategory.UNKNOWN, 
            "No matching patterns found");
    }

    /**
     * Check if text matches any pattern
     */
    private boolean matchesAny(String text, String errorCode, Pattern[] patterns) {
        if (text == null) return false;
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) return true;
        }
        if (errorCode != null) {
            for (Pattern pattern : patterns) {
                if (pattern.matcher(errorCode.toLowerCase()).find()) return true;
            }
        }
        return false;
    }

    private ProblemSubcategory getDatabaseSubcategory(String text, String errorCode) {
        if (containsAny(text, "timeout", "timed out", "connection timeout")) return ProblemSubcategory.DATABASE_TIMEOUT;
        if (containsAny(text, "connection", "connect", "refused")) return ProblemSubcategory.DATABASE_CONNECTION_FAIL;
        if (containsAny(text, "query", "syntax", "sql")) return ProblemSubcategory.DATABASE_QUERY_ERROR;
        if (containsAny(text, "deadlock", "lock")) return ProblemSubcategory.DATABASE_DEADLOCK;
        return ProblemSubcategory.DATABASE_PERFORMANCE;
    }

    private ProblemSubcategory getNetworkSubcategory(String text, String errorCode) {
        if (containsAny(text, "dns", "resolve", "host")) return ProblemSubcategory.NETWORK_DNS_FAILURE;
        if (containsAny(text, "firewall", "blocked", "forbidden")) return ProblemSubcategory.NETWORK_FIREWALL_BLOCK;
        if (containsAny(text, "latency", "slow", "delay")) return ProblemSubcategory.NETWORK_LATENCY;
        if (containsAny(text, "packet", "loss", "drop")) return ProblemSubcategory.NETWORK_PACKET_LOSS;
        if (containsAny(text, "connection refused", "refused")) return ProblemSubcategory.NETWORK_CONNECTION_REFUSED;
        return ProblemSubcategory.NETWORK_LATENCY;
    }

    private ProblemSubcategory getApplicationSubcategory(String text, String errorCode) {
        if (containsAny(text, "null pointer", "nullpointer", "npe")) return ProblemSubcategory.APPLICATION_NULL_POINTER;
        if (containsAny(text, "out of memory", "oom", "memory")) return ProblemSubcategory.APPLICATION_OUT_OF_MEMORY;
        if (containsAny(text, "timeout", "timed out")) return ProblemSubcategory.APPLICATION_TIMEOUT;
        return ProblemSubcategory.APPLICATION_EXCEPTION;
    }

    private ProblemSubcategory getInfrastructureSubcategory(String text, String errorCode) {
        if (containsAny(text, "cpu", "processor")) return ProblemSubcategory.INFRASTRUCTURE_CPU_HIGH;
        if (containsAny(text, "memory", "ram")) return ProblemSubcategory.INFRASTRUCTURE_MEMORY_EXHAUSTED;
        if (containsAny(text, "disk", "space", "storage")) return ProblemSubcategory.INFRASTRUCTURE_DISK_FULL;
        if (containsAny(text, "server", "host", "down")) return ProblemSubcategory.INFRASTRUCTURE_SERVER_DOWN;
        return ProblemSubcategory.INFRASTRUCTURE_RESOURCE_LIMIT;
    }

    private ProblemSubcategory getSecuritySubcategory(String text, String errorCode) {
        if (containsAny(text, "auth", "login", "credential")) return ProblemSubcategory.SECURITY_AUTH_FAILURE;
        if (containsAny(text, "unauthorized", "forbidden", "permission")) return ProblemSubcategory.SECURITY_AUTHORIZATION_ERROR;
        if (containsAny(text, "attack", "intrusion", "malicious")) return ProblemSubcategory.SECURITY_ATTACK;
        if (containsAny(text, "certificate", "ssl", "tls")) return ProblemSubcategory.SECURITY_CERTIFICATE_ERROR;
        return ProblemSubcategory.SECURITY_AUTH_FAILURE;
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null) return false;
        for (String keyword : keywords) {
            if (text.contains(keyword.toLowerCase())) return true;
        }
        return false;
    }

    /**
     * Check if classification resulted in unknown
     */
    private boolean isUnknownClassification(IncidentWorkflowState state) {
        return ProblemCategory.UNKNOWN.getCode().equals(state.getProblemCategory());
    }

    /**
     * Parse JSON response from LLM
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseClassificationResponse(String response) {
        try {
            // Remove markdown code blocks if present
            response = response.replaceAll("```json", "").replaceAll("```", "").trim();
            
            // Extract JSON from response (in case LLM adds extra text)
            int jsonStart = response.indexOf("{");
            int jsonEnd = response.lastIndexOf("}");
            
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                response = response.substring(jsonStart, jsonEnd + 1);
            }
            
            return objectMapper.readValue(response, Map.class);
        } catch (Exception e) {
            log.error("Failed to parse classification response: {}", response, e);
            return null;
        }
    }

    /**
     * Map string to ProblemCategory enum
     */
    private String mapToCategory(String category) {
        if (category == null) return ProblemCategory.UNKNOWN.getCode();
        
        try {
            return ProblemCategory.valueOf(category.toUpperCase()).getCode();
        } catch (IllegalArgumentException e) {
            log.warn("Unknown category: {}, defaulting to UNKNOWN", category);
            return ProblemCategory.UNKNOWN.getCode();
        }
    }

    /**
     * Map string to ProblemSubcategory enum
     */
    private String mapToSubcategory(String subcategory) {
        if (subcategory == null) return ProblemSubcategory.UNKNOWN.getCode();
        
        try {
            return ProblemSubcategory.valueOf(subcategory.toUpperCase()).getCode();
        } catch (IllegalArgumentException e) {
            log.warn("Unknown subcategory: {}, defaulting to UNKNOWN", subcategory);
            return ProblemSubcategory.UNKNOWN.getCode();
        }
    }

    /**
     * Handle classification failure with fallback
     */
    private IncidentWorkflowState handleClassificationFailure(IncidentWorkflowState state, String errorMessage) {
        state.setProblemCategory(ProblemCategory.UNKNOWN.getCode());
        state.setProblemSubcategory(ProblemSubcategory.UNKNOWN.getCode());
        state.setRouterReasoning("Classification failed: " + errorMessage);
        state.setWorkflowStatus("failed");
        state.setErrorMessage(errorMessage);
        state.addExecutionLog("Router Agent classification failed: " + errorMessage);
        
        return state;
    }

    /**
     * Validate that the state has required data for classification
     */
    private boolean validateState(IncidentWorkflowState state) {
        if (state.getAlertId() == null || state.getAlertId().isEmpty()) {
            log.warn("Invalid state: missing alert ID");
            return false;
        }
        
        if (state.getAlertTitle() == null && state.getAlertDescription() == null) {
            log.warn("Invalid state: missing both title and description");
            return false;
        }
        
        return true;
    }

    /**
     * Classification result holder
     */
    private static class ClassificationResult {
        final ProblemCategory category;
        final ProblemSubcategory subcategory;
        final String reasoning;
        
        ClassificationResult(ProblemCategory category, ProblemSubcategory subcategory, String reasoning) {
            this.category = category;
            this.subcategory = subcategory;
            this.reasoning = reasoning;
        }
    }

    // Pattern arrays for rule-based classification
    private static final Pattern[] DATABASE_PATTERNS = {
        Pattern.compile("database|db|sql|oracle|mysql|postgres|mongodb"),
        Pattern.compile("connection.*pool|jdbc|odbc"),
        Pattern.compile("deadlock|lock.*wait")
    };

    private static final Pattern[] NETWORK_PATTERNS = {
        Pattern.compile("network|dns|tcp|udp|http|https"),
        Pattern.compile("firewall|proxy|gateway"),
        Pattern.compile("latency|timeout|slow")
    };

    private static final Pattern[] APPLICATION_PATTERNS = {
        Pattern.compile("exception|stack.*trace"),
        Pattern.compile("null.*pointer|npe"),
        Pattern.compile("out.*of.*memory|oom")
    };

    private static final Pattern[] INFRASTRUCTURE_PATTERNS = {
        Pattern.compile("cpu|processor|core"),
        Pattern.compile("memory|ram|heap"),
        Pattern.compile("disk|storage|space"),
        Pattern.compile("server|host|instance")
    };

    private static final Pattern[] SECURITY_PATTERNS = {
        Pattern.compile("auth|login|credential"),
        Pattern.compile("unauthorized|forbidden|permission"),
        Pattern.compile("attack|intrusion|malicious"),
        Pattern.compile("certificate|ssl|tls")
    };

    private static final Pattern[] EXTERNAL_PATTERNS = {
        Pattern.compile("api|external|third.*party|payment"),
        Pattern.compile("service.*down|unavailable"),
        Pattern.compile("rate.*limit|throttle")
    };
}
