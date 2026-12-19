package com.chatbot.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RedisConnectionFactory redisConnectionFactory;

    @Value("${ollama.url:http://localhost:11434}")
    private String ollamaUrl;

    private final RestTemplate restTemplate = new RestTemplate();

    @GetMapping
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ollama")
    public ResponseEntity<Map<String, String>> ollamaHealth() {
        Map<String, String> response = new HashMap<>();
        try {
            restTemplate.getForObject(ollamaUrl, String.class);
            response.put("status", "UP");
        } catch (Exception e) {
            response.put("status", "DOWN");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/db")
    public ResponseEntity<Map<String, String>> dbHealth() {
        Map<String, String> response = new HashMap<>();
        try {
            entityManager.createNativeQuery("SELECT 1").getSingleResult();
            response.put("status", "UP");
        } catch (Exception e) {
            response.put("status", "DOWN");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/redis")
    public ResponseEntity<Map<String, String>> redisHealth() {
        Map<String, String> response = new HashMap<>();
        try {
            String pingResponse = redisConnectionFactory.getConnection().ping();
            if ("PONG".equalsIgnoreCase(pingResponse)) {
                response.put("status", "UP");
            } else {
                response.put("status", "DOWN");
            }
        } catch (Exception e) {
            response.put("status", "DOWN");
        }
        return ResponseEntity.ok(response);
    }
}
