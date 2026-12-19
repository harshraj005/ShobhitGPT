package com.chatbot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class OllamaService {

    private static final Logger logger = LoggerFactory.getLogger(OllamaService.class);

    @Value("${ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    private final RestTemplate restTemplate;

    public OllamaService(RestTemplateBuilder restTemplateBuilder) {
        // Set 5 minutes read timeout for heavy models like llava:7b
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(300))
                .build();
    }

    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 2000))
    public String chat(String systemPrompt, String prompt, String imageBase64) {
        String url = ollamaUrl + "/api/generate";

        Map<String, Object> body = new HashMap<>();
        body.put("model", "llava:7b");
        body.put("system", systemPrompt);
        body.put("prompt", prompt);
        body.put("stream", false);

        if (imageBase64 != null && !imageBase64.isEmpty()) {
            if (imageBase64.startsWith("data:") && !imageBase64.startsWith("data:image/")) {
                throw new RuntimeException("Only image files are supported for attachments.");
            }
            String pureBase64 = imageBase64;
            if (pureBase64.contains(",")) {
                pureBase64 = pureBase64.substring(pureBase64.indexOf(",") + 1);
            }
            body.put("images", Collections.singletonList(pureBase64));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        long startTime = System.currentTimeMillis();
        logger.info("Sending request to Ollama API: {}", url);

        try {
            ResponseEntity<Map> responseEntity = restTemplate.postForEntity(url, request, Map.class);
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Received response from Ollama in {} ms", duration);

            if (responseEntity.getBody() != null && responseEntity.getBody().containsKey("response")) {
                return (String) responseEntity.getBody().get("response");
            }
            throw new RuntimeException("Invalid response format from Ollama");
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            logger.error("Error calling Ollama API (took {} ms): {}", duration, e.getMessage());
            throw e;
        }
    }
}
