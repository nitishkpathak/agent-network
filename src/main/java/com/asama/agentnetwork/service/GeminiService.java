package com.asama.agentnetwork.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Service
public class GeminiService {

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.model}")
    private String model;

    private final RestClient restClient;
    private final JsonMapper objectMapper;

    private static final int MAX_ATTEMPTS = 3;

    public GeminiService(JsonMapper objectMapper) {
        this.objectMapper = objectMapper;

        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }

    public String generateContent(String prompt) {

        String requestBody;

        try {
            requestBody = objectMapper.writeValueAsString(
                    java.util.Map.of(
                            "contents",
                            java.util.List.of(
                                    java.util.Map.of(
                                            "parts",
                                            java.util.List.of(
                                                    java.util.Map.of(
                                                            "text", prompt
                                                    )
                                            )
                                    )
                            )
                    )
            );
        } catch (Exception exception) {
            throw new RuntimeException(
                    "Failed to create Gemini request",
                    exception
            );
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                String response = restClient.post()
                        .uri("/v1beta/models/" + model + ":generateContent")
                        .header("x-goog-api-key", apiKey)
                        .header("Content-Type", "application/json")
                        .body(requestBody)
                        .retrieve()
                        .body(String.class);

                JsonNode root = objectMapper.readTree(response);

                JsonNode textNode = root.path("candidates")
                        .path(0)
                        .path("content")
                        .path("parts")
                        .path(0)
                        .path("text");

                if (textNode.isMissingNode() || textNode.isNull()) {
                    throw new IllegalStateException(
                            "Gemini returned an empty response"
                    );
                }

                return textNode.asText();

            } catch (HttpStatusCodeException exception) {

                int statusCode = exception.getStatusCode().value();

                boolean retryable =
                        statusCode == 429 ||
                                exception.getStatusCode().is5xxServerError();

                if (!retryable || attempt == MAX_ATTEMPTS) {
                    throw new RuntimeException(
                            "Gemini API request failed: " + exception.getMessage(),
                            exception
                    );
                }

                waitBeforeRetry(attempt);

            } catch (ResourceAccessException exception) {

                if (attempt == MAX_ATTEMPTS) {
                    throw new RuntimeException(
                            "Gemini connection failed after retries",
                            exception
                    );
                }

                waitBeforeRetry(attempt);

            } catch (Exception exception) {

                throw new RuntimeException(
                        "Gemini API request failed: " + exception.getMessage(),
                        exception
                );
            }
        }

        throw new RuntimeException("Gemini request failed after all attempts");
    }

    private void waitBeforeRetry(int attempt) {

        long delay = attempt * 1000L;

        try {
            Thread.sleep(delay);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Gemini retry interrupted",
                    exception
            );
        }
    }
}