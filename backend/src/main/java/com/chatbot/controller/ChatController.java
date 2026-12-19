package com.chatbot.controller;

import com.chatbot.dto.ChatRequest;
import com.chatbot.entity.ChatHistory;
import com.chatbot.entity.User;
import com.chatbot.repository.ChatHistoryRepository;
import com.chatbot.repository.UserRepository;
import com.chatbot.service.ChatQueueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatQueueService chatQueueService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatHistoryRepository chatHistoryRepository;

    @Autowired
    private com.chatbot.config.RateLimitConfig rateLimitConfig;

    private UUID getCurrentUserId() {
        String email = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Optional<User> userOpt = userRepository.findByEmail(email);
        return userOpt.map(User::getId).orElseThrow(() -> new RuntimeException("User not found"));
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> chat(@RequestBody ChatRequest request) {
        UUID userId = getCurrentUserId();
        
        if (!rateLimitConfig.tryConsume(userId.toString())) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Too many requests. Wait 1 minute.");
            return ResponseEntity.status(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS).body(errorResponse);
        }

        String jobId = chatQueueService.enqueue(userId, request);
        Map<String, String> response = new HashMap<>();
        response.put("jobId", jobId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status/{jobId}")
    public ResponseEntity<Map<String, String>> getStatus(@PathVariable String jobId) {
        String statusValue = chatQueueService.getJobStatus(jobId);
        Map<String, String> response = new HashMap<>();
        
        if (statusValue.startsWith("DONE:")) {
            response.put("status", "DONE");
            response.put("response", statusValue.substring(5));
        } else if (statusValue.startsWith("ERROR:")) {
            response.put("status", "ERROR");
            response.put("error", statusValue.substring(6));
        } else {
            response.put("status", statusValue); // PENDING
        }
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatHistory>> getHistory() {
        UUID userId = getCurrentUserId();
        List<ChatHistory> history = chatHistoryRepository.findByUserIdOrderByCreatedAtAsc(userId);
        if (history.size() > 50) {
            history = history.subList(history.size() - 50, history.size());
        }
        return ResponseEntity.ok(history);
    }
}
