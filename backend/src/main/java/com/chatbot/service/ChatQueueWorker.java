package com.chatbot.service;

import com.chatbot.dto.ChatRequest;
import com.chatbot.dto.ChatResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
public class ChatQueueWorker {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ChatService chatService;

    @Scheduled(fixedDelay = 100)
    public void processQueue() {
        try {
            // BRPOP blocks for up to 1 second waiting for an element
            String json = redisTemplate.opsForList().rightPop("chat:queue", Duration.ofSeconds(1));
            
            if (json != null) {
                Map<String, Object> payload = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
                String jobId = (String) payload.get("jobId");
                UUID userId = UUID.fromString((String) payload.get("userId"));
                
                // Convert Map back to ChatRequest
                ChatRequest request = objectMapper.convertValue(payload.get("request"), ChatRequest.class);
                
                try {
                    ChatResponse response = chatService.chat(userId, request);
                    String doneStatus = "DONE:" + response.getResponse();
                    redisTemplate.opsForValue().set("job:" + jobId, doneStatus, Duration.ofMinutes(5));
                } catch (Exception e) {
                    log.error("Error processing job {}", jobId, e);
                    redisTemplate.opsForValue().set("job:" + jobId, "ERROR:" + e.getMessage(), Duration.ofMinutes(5));
                }
            }
        } catch (Exception e) {
            log.error("Error in queue worker", e);
        }
    }
}
