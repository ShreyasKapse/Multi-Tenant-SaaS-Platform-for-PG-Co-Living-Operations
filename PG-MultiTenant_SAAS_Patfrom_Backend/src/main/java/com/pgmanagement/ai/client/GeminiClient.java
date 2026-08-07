package com.pgmanagement.ai.client;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.pgmanagement.ai.config.GeminiProperties;
import com.pgmanagement.ai.exception.AiException;

/**
 * Thin HTTP client for the Google Gemini REST API.
 *
 * <p>
 * Uses Spring's {@link RestClient} (fluent, synchronous) to call the
 * {@code models:<model>:generateContent} endpoint. The model and API key are
 * injected from {@link GeminiProperties}; the key is sent as a {@code key}
 * query parameter as the Gemini REST API expects.
 *
 * <p>
 * This class is deliberately stateless and free of any application
 * business logic — it only knows how to talk to Gemini.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private static final double DEFAULT_TEMPERATURE = 0.3;

    private final GeminiProperties properties;
    private final RestClient restClient;

    public GeminiClient(GeminiProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;

        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "gemini.api-key is not configured. Set it in application.properties or via GEMINI_API_KEY.");
        }

        this.restClient = restClientBuilder
                .baseUrl(properties.getUrl())
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Sends a single-turn prompt to Gemini and returns the generated text.
     *
     * @param prompt the fully-built prompt (system instruction + app data + user
     *               question)
     * @return the model's text reply, trimmed
     * @throws AiException if the API call fails or no text content is returned
     */
    public String generateContent(String prompt) {
        String model = properties.getModel();

        GeminiApiRequest request = new GeminiApiRequest(
                List.of(new GeminiApiRequest.Content(
                        List.of(new GeminiApiRequest.Part(prompt)))),
                new GeminiApiRequest.GenerationConfig(DEFAULT_TEMPERATURE));

        log.debug("Calling Gemini model '{}' with prompt length {} chars", model, prompt.length());

        try {
            GeminiApiResponse response = restClient
                    .post()
                    .uri("/models/{model}:generateContent?key={apiKey}", model, properties.getApiKey())
                    .body(request)
                    .retrieve()
                    .body(GeminiApiResponse.class);

            return extractText(response);
        } catch (RestClientException ex) {
            log.error("Gemini API call failed", ex);
            throw new AiException("The AI assistant could not be reached right now. Please try again later.", ex);
        }
    }

    /**
     * Extracts the first non-blank text part from the first candidate of a
     * Gemini response.
     */
    private String extractText(GeminiApiResponse response) {
        if (response == null
                || response.candidates() == null
                || response.candidates().isEmpty()
                || response.candidates().get(0).content() == null
                || response.candidates().get(0).content().parts() == null) {

            log.warn("Gemini returned an unexpected/empty response shape");
            throw new AiException("The AI assistant returned an empty response.");
        }

        String text = response.candidates().get(0).content().parts().stream()
                .map(GeminiApiResponse.Part::text)
                .filter(part -> part != null && !part.isBlank())
                .findFirst()
                .orElse("");

        if (text.isBlank()) {
            log.warn("Gemini returned a response with no text content");
            throw new AiException("The AI assistant returned an empty response.");
        }

        return text.trim();
    }
}
