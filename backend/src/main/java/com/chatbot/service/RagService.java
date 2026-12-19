package com.chatbot.service;

import com.chatbot.entity.Document;
import com.chatbot.repository.DocumentRepository;
import com.chatbot.util.VectorConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RagService {
    private static final Logger logger = LoggerFactory.getLogger(RagService.class);
    private static final int CHUNK_SIZE = 500;
    private static final int OVERLAP = 50;

    @Autowired
    private EmbeddingService embeddingService;

    @Autowired
    private DocumentRepository documentRepository;
    
    private final VectorConverter vectorConverter = new VectorConverter();

    public String retrieveContext(String query) {
        float[] queryEmbedding = embeddingService.embed(query);
        if (queryEmbedding == null || queryEmbedding.length == 0) {
            return "";
        }

        String vectorStr = vectorConverter.convertToDatabaseColumn(queryEmbedding);
        List<Document> topDocs = documentRepository.findSimilar(vectorStr, 3);
        
        if (topDocs.isEmpty()) {
            return "";
        }

        StringBuilder context = new StringBuilder();
        for (Document doc : topDocs) {
            context.append(doc.getContent()).append("\n\n");
        }
        return context.toString().trim();
    }

    public void ingestDocument(String title, String content) {
        String[] words = content.split("\\s+");
        List<String> chunks = new ArrayList<>();
        
        for (int i = 0; i < words.length; i += (CHUNK_SIZE - OVERLAP)) {
            int end = Math.min(i + CHUNK_SIZE, words.length);
            StringBuilder chunk = new StringBuilder();
            for (int j = i; j < end; j++) {
                chunk.append(words[j]).append(" ");
            }
            chunks.add(chunk.toString().trim());
            if (end == words.length) {
                break;
            }
        }

        for (String chunkText : chunks) {
            float[] vector = embeddingService.embed(chunkText);
            if (vector != null && vector.length > 0) {
                Document doc = new Document();
                doc.setTitle(title);
                doc.setContent(chunkText);
                doc.setEmbedding(vector);
                documentRepository.save(doc);
            }
        }
        logger.info("Ingested document '{}' into {} chunks", title, chunks.size());
    }
}
