package com.pgmanagement.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for the Google Gemini AI integration.
 *
 * <p>Values are read from {@code application.properties} (or environment
 * variables via placeholders) under the {@code gemini} prefix, e.g.:
 *
 * <pre>
 * gemini.api-key=YOUR_API_KEY
 * gemini.model=gemini-2.5-flash
 * gemini.url=https://generativelanguage.googleapis.com/v1beta
 * </pre>
 *
 * <p>The API key is a secret and should never be committed in plain text to
 * version control — prefer an environment variable like
 * {@code GEMINI_API_KEY} in every real environment.
 */
@Configuration
@ConfigurationProperties(prefix = "gemini")
public class GeminiProperties {

    /** Google Gemini API key (secret). */
    private String apiKey;

    /** The Gemini model identifier to use, e.g. {@code gemini-2.5-flash}. */
    private String model;

    /** Base URL of the Gemini REST API. */
    private String url = "https://generativelanguage.googleapis.com/v1beta";
//    private String url ="";

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
