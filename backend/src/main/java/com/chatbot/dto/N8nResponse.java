package com.chatbot.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class N8nResponse {
    private String enrichedPrompt;
    private List<String> sources;
}
