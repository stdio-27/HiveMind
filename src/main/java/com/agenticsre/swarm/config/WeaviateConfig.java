package com.agenticsre.swarm.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for embedding model and in-memory embedding store
 * Supports RAG (Retrieval-Augmented Generation) for the Investigator Agent
 */
@Configuration
@Slf4j
public class WeaviateConfig {

    @Value("${langchain4j.googleai.embedding-model.api-key:}")
    private String geminiApiKey;

    @Value("${langchain4j.googleai.embedding-model.model-name:models/text-embedding-004}")
    private String embeddingModel;

    @Value("${langchain4j.googleai.embedding-model.timeout:30s}")
    private String embeddingTimeout;

    /**
     * Configure Google Gemini embedding model for vector embeddings
     * Used to convert text to vectors for semantic search
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        if (geminiApiKey == null || geminiApiKey.trim().isEmpty()) {
            log.warn("Gemini API key not configured for embedding model");
        }
        
        log.info("Configuring Gemini Embedding Model: {}", embeddingModel);
        
        return GoogleAiEmbeddingModel.builder()
                .apiKey(geminiApiKey)
                .modelName(embeddingModel)
                .timeout(parseDuration(embeddingTimeout))
                .build();
    }

    /**
     * Configure in-memory embedding store for vector similarity search
     * Stores text segments and their embeddings for RAG
     */
    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        log.info("Configuring InMemoryEmbeddingStore for vector similarity search");
        return new InMemoryEmbeddingStore<>();
    }

    /**
     * Parse duration string to Duration object
     */
    private java.time.Duration parseDuration(String duration) {
        try {
            if (duration.endsWith("s")) {
                return java.time.Duration.ofSeconds(Long.parseLong(duration.replace("s", "")));
            } else if (duration.endsWith("m")) {
                return java.time.Duration.ofMinutes(Long.parseLong(duration.replace("m", "")));
            } else if (duration.endsWith("h")) {
                return java.time.Duration.ofHours(Long.parseLong(duration.replace("h", "")));
            }
            return java.time.Duration.ofSeconds(30); // default
        } catch (Exception e) {
            log.warn("Failed to parse duration '{}', using default 30s", duration);
            return java.time.Duration.ofSeconds(30);
        }
    }
}
