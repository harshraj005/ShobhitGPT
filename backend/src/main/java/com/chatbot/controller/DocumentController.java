package com.chatbot.controller;

import com.chatbot.dto.DocumentRequest;
import com.chatbot.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class DocumentController {

    @Autowired
    private RagService ragService;

    @PostMapping("/ingest")
    public ResponseEntity<?> ingestDocument(@RequestBody DocumentRequest request) {
        if (request.getTitle() == null || request.getContent() == null) {
            return ResponseEntity.badRequest().body("Title and content are required.");
        }
        
        try {
            ragService.ingestDocument(request.getTitle(), request.getContent());
            return ResponseEntity.ok("Document ingested successfully.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Failed to ingest document: " + e.getMessage());
        }
    }
}
