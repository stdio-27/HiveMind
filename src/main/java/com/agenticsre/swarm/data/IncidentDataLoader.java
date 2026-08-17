package com.agenticsre.swarm.data;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Data loader for populating embedding store with sample historical incidents
 * Runs on application startup if the database is empty
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class IncidentDataLoader implements CommandLineRunner {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    @Override
    public void run(String... args) {
        log.info("Checking if Weaviate vector database needs to be populated with sample data...");
        
        try {
            // Check if collection exists and has data
            // For now, we'll always load sample data for demonstration
            loadSampleIncidents();
            
        } catch (Exception e) {
            log.error("Failed to load sample incident data", e);
            // Don't fail startup if data loading fails
        }
    }

    /**
     * Load sample historical incidents into embedding store
     */
    private void loadSampleIncidents() {
        log.info("Loading sample historical incidents into embedding store...");
        
        List<SampleIncident> sampleIncidents = createSampleIncidents();
        
        for (SampleIncident incident : sampleIncidents) {
            try {
                // Create text content for embedding
                String textToEmbed = String.format(
                    "Title: %s\nDescription: %s\nResolution: %s",
                    incident.title, incident.description, incident.resolution
                );
                
                // Try to generate embedding for the incident
                // If embedding model fails, skip this incident (category matching will be used)
                try {
                    dev.langchain4j.data.embedding.Embedding embedding = embeddingModel.embed(textToEmbed).content();
                    
                    // Create TextSegment with metadata
                    TextSegment segment = TextSegment.from(textToEmbed);
                    segment.metadata().put("incidentId", incident.incidentId);
                    segment.metadata().put("title", incident.title);
                    segment.metadata().put("category", incident.category);
                    segment.metadata().put("subcategory", incident.subcategory);
                    segment.metadata().put("description", incident.description);
                    segment.metadata().put("resolution", incident.resolution);
                    segment.metadata().put("runbook", incident.runbook);
                    
                    // Store in embedding store
                    embeddingStore.add(embedding, segment);
                    
                    log.info("Sample incident stored in embedding store: {} (category: {})", 
                            incident.title, incident.category);
                } catch (Exception embeddingError) {
                    log.warn("Failed to generate embedding for incident: {} - will use category matching fallback", 
                            incident.title);
                }
                
            } catch (Exception e) {
                log.error("Failed to process sample incident: {}", incident.title, e);
            }
        }
        
        log.info("Sample incident data loading complete. Processed {} incidents.", sampleIncidents.size());
    }

    /**
     * Create sample historical incidents for demonstration
     */
    private List<SampleIncident> createSampleIncidents() {
        List<SampleIncident> incidents = new ArrayList<>();
        
        // Database incidents
        incidents.add(new SampleIncident(
            "DB-001",
            "Database connection timeout during peak load",
            "database",
            "database_timeout",
            "Payment service experienced database connection timeouts during Black Friday peak. Connection pool exhausted.",
            "Increased connection pool size from 50 to 200 and implemented connection retry logic. Added database load balancing.",
            "database-connection-pool-runbook.md"
        ));
        
        incidents.add(new SampleIncident(
            "DB-002",
            "Slow query performance after schema migration",
            "database",
            "database_performance",
            "After adding new indexes, query performance degraded significantly. CPU usage spiked on database servers.",
            "Analyzed query execution plans, removed redundant indexes, and updated statistics. Performance improved by 60%.",
            "query-optimization-runbook.md"
        ));
        
        // Network incidents
        incidents.add(new SampleIncident(
            "NET-001",
            "Intermittent network packet loss between services",
            "network",
            "network_latency",
            "Microservices experiencing 5-10% packet loss causing request failures. Network latency increased from 20ms to 500ms.",
            "Identified faulty network switch. Replaced switch and configured redundant network paths. Latency returned to normal.",
            "network-troubleshooting-runbook.md"
        ));
        
        // Application incidents
        incidents.add(new SampleIncident(
            "APP-001",
            "Memory leak in payment processing service",
            "application",
            "memory_leak",
            "Payment service memory usage increased steadily over 24 hours until OOM killed. Restart required every 6 hours.",
            "Found uncached thread-local variables in payment processing code. Fixed by implementing proper cleanup and adding memory monitoring.",
            "memory-leak-detection-runbook.md"
        ));
        
        // External API incidents
        incidents.add(new SampleIncident(
            "EXT-001",
            "Payment gateway API returning 503 errors",
            "external",
            "external_api_failure",
            "Payment gateway API sporadically returning 503 Service Unavailable. SSL handshake timeouts in 15% of requests.",
            "Contacted payment gateway provider - they were experiencing DDoS attack. Implemented circuit breaker pattern and fallback provider.",
            "api-circuit-breaker-runbook.md"
        ));
        
        incidents.add(new SampleIncident(
            "EXT-002",
            "Third-party authentication service outage",
            "external",
            "external_service_outage",
            "OAuth provider experienced 2-hour outage preventing user logins. No fallback mechanism in place.",
            "Implemented token caching with 24-hour TTL and added secondary OAuth provider. Reduced single point of failure.",
            "oauth-fallback-runbook.md"
        ));
        
        // Infrastructure incidents
        incidents.add(new SampleIncident(
            "INF-001",
            "Disk space exhaustion on application servers",
            "infrastructure",
            "disk_space",
            "Application servers ran out of disk space due to excessive log files. Services stopped unexpectedly.",
            "Implemented log rotation with 7-day retention. Added disk space monitoring alerts at 80% threshold.",
            "log-management-runbook.md"
        ));
        
        // Security incidents
        incidents.add(new SampleIncident(
            "SEC-001",
            "Suspicious API activity detected",
            "security",
            "security_breach",
            "Unusual API call patterns detected from unknown IP addresses. Potential credential theft suspected.",
            "Revoked compromised API keys, implemented IP whitelisting, and added rate limiting. No data confirmed stolen.",
            "security-incident-response-runbook.md"
        ));
        
        return incidents;
    }

    /**
     * Sample incident data structure
     */
    private static class SampleIncident {
        String incidentId;
        String title;
        String category;
        String subcategory;
        String description;
        String resolution;
        String runbook;
        
        SampleIncident(String incidentId, String title, String category, String subcategory, 
                       String description, String resolution, String runbook) {
            this.incidentId = incidentId;
            this.title = title;
            this.category = category;
            this.subcategory = subcategory;
            this.description = description;
            this.resolution = resolution;
            this.runbook = runbook;
        }
    }
}
