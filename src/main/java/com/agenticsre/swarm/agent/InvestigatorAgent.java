package com.agenticsre.swarm.agent;

import com.agenticsre.swarm.workflow.IncidentWorkflowState;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Investigator Agent that uses RAG (Retrieval-Augmented Generation)
 * Searches vector database for similar historical incidents and runbooks
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class InvestigatorAgent {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    /**
     * Investigate the incident by searching for similar historical incidents
     */
    public IncidentWorkflowState investigate(IncidentWorkflowState state) {
        log.info("Investigator Agent starting investigation for alert: {}", state.getAlertId());

        try {
            // Create search query from incident details
            String searchQuery = buildSearchQuery(state);
            
            // Try to generate embedding for the search query
            dev.langchain4j.data.embedding.Embedding embedding = null;
            try {
                embedding = embeddingModel.embed(searchQuery).content();
            } catch (Exception embeddingError) {
                log.warn("Failed to generate embedding for investigation, will use category matching fallback: {}", embeddingError.getMessage());
            }
            
            // Search for similar incidents using vector similarity or category matching fallback
            List<IncidentWorkflowState.HistoricalIncident> similarIncidents = 
                searchSimilarIncidents(embedding, state.getProblemCategory());
            
            // Update state with search results
            state.setSimilarIncidents(similarIncidents);
            
            // Generate investigation summary
            String summary = generateInvestigationSummary(state, similarIncidents);
            state.setInvestigatorSummary(summary);
            
            // Extract relevant runbooks
            List<String> runbooks = extractRunbooks(similarIncidents);
            state.setRelevantRunbooks(runbooks);
            
            log.info("Investigator Agent completed investigation for alert: {} - Found {} similar incidents", 
                    state.getAlertId(), similarIncidents.size());
            
            return state;
            
        } catch (Exception e) {
            log.error("Investigator Agent failed for alert: {}", state.getAlertId(), e);
            state.setErrorMessage("Investigation failed: " + e.getMessage());
            state.setInvestigatorSummary("Investigation failed due to error: " + e.getMessage());
            return state;
        }
    }

    /**
     * Build search query from incident details
     */
    private String buildSearchQuery(IncidentWorkflowState state) {
        return String.format("%s %s %s %s %s %s",
            state.getAlertTitle(),
            state.getAlertDescription(),
            state.getProblemCategory(),
            state.getProblemSubcategory(),
            state.getService(),
            state.getErrorCode()
        );
    }

    /**
     * Search for similar incidents using vector similarity
     * Uses embedding store for semantic search
     */
    private List<IncidentWorkflowState.HistoricalIncident> searchSimilarIncidents(
            dev.langchain4j.data.embedding.Embedding embedding, String category) {
        
        List<IncidentWorkflowState.HistoricalIncident> incidents = new ArrayList<>();
        
        // If embedding is null, use category matching directly
        if (embedding == null) {
            log.info("No embedding available, using category matching for: {}", category);
            incidents.addAll(getSampleIncidentsByCategory(category));
            return incidents;
        }
        
        try {
            // Perform vector similarity search using embedding store
            EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                    .queryEmbedding(embedding)
                    .maxResults(5)
                    .minScore(0.7)
                    .build();
            
            EmbeddingSearchResult<TextSegment> result = embeddingStore.search(request);
            List<EmbeddingMatch<TextSegment>> matches = result.matches();
            
            log.info("Found {} similar incidents using vector similarity search", matches.size());
            
            // Convert matches to HistoricalIncident objects
            for (EmbeddingMatch<TextSegment> match : matches) {
                TextSegment segment = match.embedded();
                String incidentId = match.embedded().metadata().getString("incidentId");
                String title = match.embedded().metadata().getString("title");
                String description = match.embedded().metadata().getString("description");
                String resolution = match.embedded().metadata().getString("resolution");
                double similarity = match.score();
                
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    incidentId, title, description, resolution, similarity
                ));
            }
            
            // Fallback to category matching if no vector results
            if (incidents.isEmpty()) {
                log.info("No vector matches found, falling back to category matching");
                incidents.addAll(getSampleIncidentsByCategory(category));
            }
            
        } catch (Exception e) {
            log.error("Failed to search embedding store, falling back to category matching", e);
            incidents.addAll(getSampleIncidentsByCategory(category));
        }
        
        return incidents;
    }

    /**
     * Get sample incidents by category (in-memory fallback)
     */
    private List<IncidentWorkflowState.HistoricalIncident> getSampleIncidentsByCategory(String category) {
        List<IncidentWorkflowState.HistoricalIncident> incidents = new ArrayList<>();
        
        switch (category) {
            case "database":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "DB-001", "Database connection timeout during peak load",
                    "Payment service experienced database connection timeouts during Black Friday peak. Connection pool exhausted.",
                    "Increased connection pool size from 50 to 200 and implemented connection retry logic.",
                    0.85
                ));
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "DB-002", "Slow query performance after schema migration",
                    "After adding new indexes, query performance degraded significantly. CPU usage spiked on database servers.",
                    "Analyzed query execution plans, removed redundant indexes, and updated statistics. Performance improved by 60%.",
                    0.78
                ));
                break;
            case "external":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "EXT-001", "Payment gateway API returning 503 errors",
                    "Payment gateway API sporadically returning 503 Service Unavailable. SSL handshake timeouts in 15% of requests.",
                    "Contacted payment gateway provider - they were experiencing DDoS attack. Implemented circuit breaker pattern and fallback provider.",
                    0.92
                ));
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "EXT-002", "Third-party authentication service outage",
                    "OAuth provider experienced 2-hour outage preventing user logins. No fallback mechanism in place.",
                    "Implemented token caching with 24-hour TTL and added secondary OAuth provider. Reduced single point of failure.",
                    0.75
                ));
                break;
            case "network":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "NET-001", "Intermittent network packet loss between services",
                    "Microservices experiencing 5-10% packet loss causing request failures. Network latency increased from 20ms to 500ms.",
                    "Identified faulty network switch. Replaced switch and configured redundant network paths. Latency returned to normal.",
                    0.88
                ));
                break;
            case "application":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "APP-001", "Memory leak in payment processing service",
                    "Payment service memory usage increased steadily over 24 hours until OOM killed. Restart required every 6 hours.",
                    "Found uncached thread-local variables in payment processing code. Fixed by implementing proper cleanup and adding memory monitoring.",
                    0.81
                ));
                break;
            case "infrastructure":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "INF-001", "Disk space exhaustion on application servers",
                    "Application servers ran out of disk space due to excessive log files. Services stopped unexpectedly.",
                    "Implemented log rotation with 7-day retention. Added disk space monitoring alerts at 80% threshold.",
                    0.76
                ));
                break;
            case "security":
                incidents.add(new IncidentWorkflowState.HistoricalIncident(
                    "SEC-001", "Suspicious API activity detected",
                    "Unusual API call patterns detected from unknown IP addresses. Potential credential theft suspected.",
                    "Revoked compromised API keys, implemented IP whitelisting, and added rate limiting. No data confirmed stolen.",
                    0.89
                ));
                break;
        }
        
        return incidents;
    }

    /**
     * Generate investigation summary from similar incidents
     */
    private String generateInvestigationSummary(
            IncidentWorkflowState state,
            List<IncidentWorkflowState.HistoricalIncident> similarIncidents) {
        
        if (similarIncidents.isEmpty()) {
            return String.format(
                "Investigation completed for %s incident in %s. No similar historical incidents found in database. " +
                "This appears to be a new or unique issue requiring manual investigation.",
                state.getProblemCategory(),
                state.getService()
            );
        }
        
        return String.format(
            "Investigation completed for %s incident in %s. Found %d similar historical incidents. " +
            "Reviewing patterns from past incidents to identify potential solutions.",
            state.getProblemCategory(),
            state.getService(),
            similarIncidents.size()
        );
    }

    /**
     * Extract relevant runbooks from similar incidents
     */
    private List<String> extractRunbooks(
            List<IncidentWorkflowState.HistoricalIncident> similarIncidents) {
        
        List<String> runbooks = new ArrayList<>();
        
        // Extract runbooks based on incident patterns
        for (IncidentWorkflowState.HistoricalIncident incident : similarIncidents) {
            String runbook = getRunbookForIncident(incident.getIncidentId());
            if (runbook != null) {
                runbooks.add(runbook);
            }
        }
        
        return runbooks;
    }

    /**
     * Get runbook name for incident ID
     */
    private String getRunbookForIncident(String incidentId) {
        switch (incidentId) {
            case "DB-001":
                return "database-connection-pool-runbook.md";
            case "DB-002":
                return "query-optimization-runbook.md";
            case "EXT-001":
                return "api-circuit-breaker-runbook.md";
            case "EXT-002":
                return "oauth-fallback-runbook.md";
            case "NET-001":
                return "network-troubleshooting-runbook.md";
            case "APP-001":
                return "memory-leak-detection-runbook.md";
            case "INF-001":
                return "log-management-runbook.md";
            case "SEC-001":
                return "security-incident-response-runbook.md";
            default:
                return null;
        }
    }
}
