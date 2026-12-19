package com.chatbot.dto;

import lombok.Data;

@Data
public class ChatRequest {
    private String message;
    private String imageBase64;
}
