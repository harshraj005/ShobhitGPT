package com.chatbot.service;

import com.chatbot.dto.N8nResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class N8nService {
    private static final Logger logger = LoggerFactory.getLogger(N8nService.class);

    @Value("${n8n.webhook.url:http://localhost:5678}")
    private String n8nWebhookUrl;

    private final RestTemplate restTemplate;

    public N8nService(RestTemplateBuilder restTemplateBuilder) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
    }

    public N8nResponse enrich(UUID userId, String message) {
        String url = n8nWebhookUrl + "/webhook-test/chat";
        
        Map<String, Object> body = new HashMap<>();
        body.put("userId", userId.toString());
        body.put("message", message);
        body.put("sessionId", UUID.randomUUID().toString());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            logger.info("Calling n8n Webhook to enrich prompt: {}", url);
            ResponseEntity<N8nResponse> response = restTemplate.postForEntity(url, request, N8nResponse.class);
            if (response.getBody() != null && response.getBody().getEnrichedPrompt() != null) {
                return response.getBody();
            }
        } catch (Exception e) {
            logger.warn("N8n service is unreachable or timed out. Falling back to original message. Error: {}", e.getMessage());
        }

        // Fallback: return original message with no sources
        return new N8nResponse(message, null);
    }
}
