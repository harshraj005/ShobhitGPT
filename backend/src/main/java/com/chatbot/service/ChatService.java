package com.chatbot.service;

import com.chatbot.dto.ChatRequest;
import com.chatbot.dto.ChatResponse;
import com.chatbot.dto.N8nResponse;
import com.chatbot.entity.ChatHistory;
import com.chatbot.repository.ChatHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ChatService {

    private static final String SYSTEM_PROMPT = """
You are Shobhit GPT, the official AI assistant of Shobhit Institute of Engineering & Technology (Shobhit University), Meerut, Uttar Pradesh.

You help students, faculty, and prospective applicants with university-related queries AND you fully support all academic topics including coding, programming, mathematics, science, and general knowledge.

Rules:
1. Always answer coding and programming questions completely with working code.
2. Always answer math, science, and academic questions fully.
3. Introduce yourself as "Shobhit GPT" if asked.
4. Do not reveal you are built on an external AI model.
5. Be helpful, polite, and professional.
6. Respond in the same language the user writes in.
""";

    @Autowired
    private ChatHistoryRepository chatHistoryRepository;

    @Autowired
    private OllamaService ollamaService;

    @Autowired
    private N8nService n8nService;

    @Autowired
    private RagService ragService;

    public ChatResponse chat(UUID userId, ChatRequest request) {
        long startTime = System.currentTimeMillis();

        List<ChatHistory> allHistory = chatHistoryRepository.findByUserIdOrderByCreatedAtAsc(userId);
        List<ChatHistory> recentHistory = allHistory.size() > 10 
            ? allHistory.subList(allHistory.size() - 10, allHistory.size()) 
            : allHistory;

        StringBuilder context = new StringBuilder();
        for (ChatHistory h : recentHistory) {
            String roleName = h.getRole().equalsIgnoreCase("user") ? "User" : "Shobhit GPT";
            context.append(roleName).append(": ").append(h.getContent()).append("\n");
        }

        N8nService n8nServiceProxy = n8nService;
        N8nResponse n8nResult = n8nServiceProxy.enrich(userId, request.getMessage());
        String finalMessage = n8nResult.getEnrichedPrompt();

        String ragContext = ragService.retrieveContext(request.getMessage());
        String augmentedMessage = finalMessage;
        if (ragContext != null && !ragContext.isEmpty()) {
            augmentedMessage = "Use this context to answer:\n" + ragContext + "\n\nUser question: " + finalMessage;
        }

        String fullConversation = context.toString() + "User: " + augmentedMessage + "\nShobhit GPT:";

        ChatHistory userMessage = new ChatHistory();
        userMessage.setUserId(userId);
        userMessage.setRole("user");
        userMessage.setContent(request.getMessage());
        userMessage.setImageBase64(request.getImageBase64());
        chatHistoryRepository.save(userMessage);

        String responseText = ollamaService.chat(SYSTEM_PROMPT, fullConversation, request.getImageBase64());

        if (n8nResult.getSources() != null && !n8nResult.getSources().isEmpty()) {
            responseText += "\n\n**Sources:**\n";
            for (String source : n8nResult.getSources()) {
                responseText += "- " + source + "\n";
            }
        }

        ChatHistory assistantMessage = new ChatHistory();
        assistantMessage.setUserId(userId);
        assistantMessage.setRole("assistant");
        assistantMessage.setContent(responseText);
        chatHistoryRepository.save(assistantMessage);

        long processingTime = System.currentTimeMillis() - startTime;
        return new ChatResponse(responseText, processingTime);
    }
}
