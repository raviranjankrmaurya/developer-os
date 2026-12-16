package com.raviranjan.os.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.raviranjan.os.domain.entity.AiConfiguration;
import com.raviranjan.os.repository.AiConfigurationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Gemini implementation of {@link AiTextGenerator}, reusing the platform's existing AI config. */
@Component
public class GeminiTextGenerator implements AiTextGenerator {

    private static final Logger log = LoggerFactory.getLogger(GeminiTextGenerator.class);
    private static final String DEFAULT_MODEL = "gemini-1.5-flash";

    private final AiConfigurationRepository configurationRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Value("${app.integrations.ai.gemini-api-key:}")
    private String envApiKey;

    public GeminiTextGenerator(AiConfigurationRepository configurationRepository, ObjectMapper objectMapper) {
        this.configurationRepository = configurationRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isConfigured() {
        return resolveKey() != null;
    }

    @Override
    public Draft generate(String instruction, String context, int maxTokens) {
        String apiKey = resolveKey();
        if (apiKey == null) {
            throw new IllegalStateException("AI is not configured: set GEMINI_API_KEY");
        }
        AiConfiguration config = configurationRepository.findAll().stream().findFirst().orElse(null);
        String model = config != null && config.getModelName() != null && !config.getModelName().isBlank()
                ? config.getModelName().trim() : DEFAULT_MODEL;

        String prompt = instruction + "\n\nOWNER CONTENT (the only facts you may use):\n" + context
                + "\n\nWrite only the requested text. No preamble, no quotes, no markdown fences.";

        try {
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of("temperature", 0.4, "maxOutputTokens", maxTokens));
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json")
                    // Header, not ?key=, so the key never lands in a URL or a log line.
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("AI provider responded with HTTP {}", response.statusCode());
                throw new IllegalStateException("The AI provider refused the request (HTTP " + response.statusCode() + ")");
            }
            JsonNode root = objectMapper.readTree(response.body());
            String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim();
            if (text.isEmpty()) {
                throw new IllegalStateException("The AI provider returned nothing usable");
            }
            return new Draft(text, model, prompt.length(), text.length());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The AI request was interrupted");
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.warn("AI request failed: {}", e.getMessage());
            throw new IllegalStateException("The AI provider could not be reached");
        }
    }

    private String resolveKey() {
        AiConfiguration config = configurationRepository.findAll().stream().findFirst().orElse(null);
        if (config != null && config.getApiKey() != null && !config.getApiKey().isBlank()) {
            return config.getApiKey().trim();
        }
        return envApiKey != null && !envApiKey.isBlank() ? envApiKey.trim() : null;
    }
}
