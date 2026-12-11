package com.taskflow.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.taskflow.exception.GeminiUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;

@Service
public class GeminiSummaryClient {
    private static final int MAX_ATTEMPTS = 3;
    private final GeminiTransport transport;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public GeminiSummaryClient(
            GeminiTransport transport,
            ObjectMapper objectMapper,
            @Value("${app.gemini-api-key:}") String apiKey,
            @Value("${app.gemini-model:gemini-2.5-flash}") String model) {
        this.transport = transport;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    public String summarize(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new GeminiUnavailableException("Gemini is not configured: GEMINI_API_KEY is missing");
        }

        String requestBody;
        try {
            var root = objectMapper.createObjectNode();
            root.putArray("contents").addObject()
                .putArray("parts").addObject().put("text", prompt);
            root.putObject("generationConfig")
                .put("temperature", 0.3)
                .put("maxOutputTokens", 512);
            requestBody = objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new GeminiUnavailableException("Could not prepare the Gemini request", e);
        }

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent"))
            .timeout(Duration.ofSeconds(15))
            .header("Content-Type", "application/json")
            .header("x-goog-api-key", apiKey)
            .POST(HttpRequest.BodyPublishers.ofString(requestBody))
            .build();

        Exception lastFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                GeminiTransport.GeminiResponse response = transport.send(request);
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    if (!isRetryable(response.statusCode())) {
                        throw new GeminiUnavailableException("Gemini rejected the request (HTTP "
                            + response.statusCode() + ")");
                    }
                    lastFailure = new IOException("Gemini returned HTTP " + response.statusCode());
                } else {
                    String text = extractText(response.body());
                    if (!text.isBlank()) return text;
                    lastFailure = new IOException("Gemini returned an empty summary");
                }
            } catch (GeminiUnavailableException e) {
                throw e;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new GeminiUnavailableException("Gemini request was interrupted", e);
            } catch (IOException | RuntimeException e) {
                lastFailure = e;
            }

            if (attempt < MAX_ATTEMPTS) {
                try {
                    Thread.sleep(100L * attempt);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new GeminiUnavailableException("Gemini retry was interrupted", e);
                }
            }
        }
        throw new GeminiUnavailableException("Gemini did not respond after " + MAX_ATTEMPTS + " attempts", lastFailure);
    }

    private String extractText(String responseBody) throws IOException {
        JsonNode candidate = objectMapper.readTree(responseBody).path("candidates").path(0);
        if ("MAX_TOKENS".equals(candidate.path("finishReason").asText())) return "";
        JsonNode parts = candidate.path("content").path("parts");
        StringBuilder text = new StringBuilder();
        for (JsonNode part : parts) {
            if (part.path("thought").asBoolean(false)) continue;
            JsonNode partText = part.path("text");
            if (partText.isTextual()) {
                if (!text.isEmpty()) text.append('\n');
                text.append(partText.asText());
            }
        }
        return text.toString().trim();
    }

    private boolean isRetryable(int statusCode) {
        return statusCode == 408 || statusCode == 429 || statusCode >= 500;
    }
}
