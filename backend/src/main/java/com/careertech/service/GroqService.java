
package com.careertech.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GroqService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GroqService(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            @Value("${GROQ_API_KEY:}") String apiKey,
@Value("${GROQ_MODEL:openai/gpt-oss-20b}") String model) {

        this.restClient = builder
                .baseUrl("https://api.groq.com/openai/v1")
                .build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String generate(String prompt, String fallback) {
        if (!isConfigured()) {
            return fallback + "\n\nAI is not configured. Set GROQ_API_KEY.";
        }

        try {
            Map<String, Object> request = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "user", "content", prompt)
                    ),
                    "temperature", 0.4,
                    "max_completion_tokens", 1200
            );

            String response = restClient.post()
                    .uri("/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            JsonNode content = objectMapper.readTree(response)
                    .path("choices").path(0)
                    .path("message").path("content");

            if (content.isMissingNode() || content.isNull()
                    || content.asText().isBlank()) {
                return "The AI provider returned an empty response.";
            }

            return content.asText();

        } catch (Exception ex) {
            return "AI request failed: " + safeMessage(ex);
        }
    }

    private String safeMessage(Exception ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return "Unknown provider error";
        }
        return message.length() > 300
                ? message.substring(0, 300)
                : message;
    }
}
