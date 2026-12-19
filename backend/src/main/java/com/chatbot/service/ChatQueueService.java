package com.chatbot.service;

import com.chatbot.dto.ChatRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ChatQueueService {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    public String enqueue(UUID userId, ChatRequest request) {
        String jobId = UUID.randomUUID().toString();
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("jobId", jobId);
        payload.put("userId", userId.toString());
        payload.put("request", request);
        
        try {
            String json = objectMapper.writeValueAsString(payload);
            redisTemplate.opsForList().leftPush("chat:queue", json);
            redisTemplate.opsForValue().set("job:" + jobId, "PENDING", Duration.ofMinutes(5));
            return jobId;
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize queue payload", e);
        }
    }

    public String getJobStatus(String jobId) {
        String status = redisTemplate.opsForValue().get("job:" + jobId);
        if (status == null) {
            return "ERROR:Job not found or expired";
        }
        return status;
    }
}
