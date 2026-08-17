package com.agenticsre.swarm.config;

import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@Slf4j
public class LangChain4jConfig {

    @Value("${langchain4j.googleai.chat-model.api-key:}")
    private String apiKey;

    @Value("${langchain4j.googleai.chat-model.model-name:gemini-3.5-flash}")
    private String model;

    @Value("${langchain4j.googleai.chat-model.temperature:0.1}")
    private Double temperature;

    @Value("${langchain4j.googleai.chat-model.max-tokens:2000}")
    private Integer maxTokens;

    @Value("${langchain4j.googleai.chat-model.timeout:60s}")
    private Duration timeout;

    @Bean
    public GoogleAiGeminiChatModel geminiChatModel() {
        log.info("Configuring Gemini Chat Model: {}", model);
        
        if (apiKey == null || apiKey.trim().isEmpty()) {
            log.warn("Gemini API key not configured. LLM features will not work properly.");
            log.warn("Set GEMINI_API_KEY environment variable or langchain4j.gemini.api-key property.");
        }

        return GoogleAiGeminiChatModel.builder()
                .apiKey(apiKey)
                .modelName(model)
                .temperature(temperature)
                .maxOutputTokens(maxTokens)
                .timeout(timeout)
                .build();
    }
}
