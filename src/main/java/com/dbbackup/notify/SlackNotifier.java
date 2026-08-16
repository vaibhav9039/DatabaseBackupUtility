package com.dbbackup.notify;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Slack implementation of NotificationService.
 */
public class SlackNotifier implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(SlackNotifier.class);
    
    private final String webhookUrl;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public SlackNotifier(String webhookUrl) {
        this.webhookUrl = webhookUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public void send(String subject, String message, boolean success) {
        if (!isConfigured()) {
            logger.debug("Slack notifier is not configured. Skipping notification.");
            return;
        }
        
        try {
            String color = success ? "good" : "danger";
            String icon = success ? "✅" : "❌";
            String text = icon + " " + subject;
            
            Map<String, Object> payload = Map.of(
                "text", text,
                "attachments", List.of(
                    Map.of(
                        "color", color,
                        "text", message
                    )
                )
            );
            
            String jsonBody = objectMapper.writeValueAsString(payload);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
                    
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                logger.warn("Failed to send Slack notification. HTTP status: {}, Response: {}", response.statusCode(), response.body());
            } else {
                logger.info("Successfully sent Slack notification.");
            }
        } catch (Exception e) {
            logger.warn("Exception while sending Slack notification", e);
        }
    }

    @Override
    public String getChannelName() {
        return "Slack";
    }

    @Override
    public boolean isConfigured() {
        return webhookUrl != null && !webhookUrl.trim().isEmpty();
    }
}
