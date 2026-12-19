package com.chatbot.service;

import com.chatbot.config.AbstractIntegrationTest;
import com.chatbot.entity.Document;
import com.chatbot.repository.DocumentRepository;
import com.chatbot.util.VectorConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@Transactional
class RagServiceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private DocumentRepository documentRepository;

    // Mock ALL services that make external network calls so the Spring context
    // starts cleanly without real Ollama / N8n connections
    @MockBean
    private EmbeddingService embeddingService;

    @MockBean
    private OllamaService ollamaService;

    @MockBean
    private N8nService n8nService;

    private final VectorConverter vectorConverter = new VectorConverter();

    // Helper: 768-dim vector with a single "hot" dimension
    private static float[] sparseVector(int hotIndex, float value) {
        float[] vec = new float[768];
        vec[hotIndex] = value;
        return vec;
    }

    @BeforeEach
    void setUp() {
        documentRepository.deleteAll();
    }

    @Test
    @DisplayName("findSimilar should return the document whose embedding is closest to the query vector")
    void shouldReturnClosestDocumentByCosineDistance() {
        float[] embedding1 = sparseVector(0, 1.0f);   // closest to query (hot at dim 0)
        float[] embedding2 = sparseVector(100, 1.0f); // far
        float[] embedding3 = sparseVector(200, 1.0f); // far

        Document doc1 = new Document();
        doc1.setTitle("Closest Document");
        doc1.setContent("This document should be returned first.");
        doc1.setEmbedding(embedding1);

        Document doc2 = new Document();
        doc2.setTitle("Medium Document");
        doc2.setContent("This document is farther away.");
        doc2.setEmbedding(embedding2);

        Document doc3 = new Document();
        doc3.setTitle("Farthest Document");
        doc3.setContent("This document is the farthest away.");
        doc3.setEmbedding(embedding3);

        documentRepository.saveAll(Arrays.asList(doc1, doc2, doc3));
        documentRepository.flush();

        float[] queryEmbedding = sparseVector(0, 0.9f);
        String queryVectorStr = vectorConverter.convertToDatabaseColumn(queryEmbedding);

        when(embeddingService.embed(anyString())).thenReturn(queryEmbedding);

        List<Document> results = documentRepository.findSimilar(queryVectorStr, 1);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("Closest Document");
    }

    @Test
    @DisplayName("findSimilar with limit=3 should return all three documents ordered by similarity")
    void shouldReturnDocumentsOrderedBySimilarity() {
        float[] embedding1 = sparseVector(0, 1.0f);
        float[] embedding2 = sparseVector(100, 1.0f);
        float[] embedding3 = sparseVector(200, 1.0f);

        Document doc1 = new Document();
        doc1.setTitle("First");
        doc1.setContent("Content A");
        doc1.setEmbedding(embedding1);

        Document doc2 = new Document();
        doc2.setTitle("Second");
        doc2.setContent("Content B");
        doc2.setEmbedding(embedding2);

        Document doc3 = new Document();
        doc3.setTitle("Third");
        doc3.setContent("Content C");
        doc3.setEmbedding(embedding3);

        documentRepository.saveAll(Arrays.asList(doc1, doc2, doc3));
        documentRepository.flush();

        float[] queryEmbedding = sparseVector(0, 0.9f);
        String queryVectorStr = vectorConverter.convertToDatabaseColumn(queryEmbedding);

        when(embeddingService.embed(anyString())).thenReturn(queryEmbedding);

        List<Document> results = documentRepository.findSimilar(queryVectorStr, 3);

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getTitle()).isEqualTo("First");
    }

    @Test
    @DisplayName("findSimilar should return empty list when no documents exist")
    void shouldReturnEmptyListWhenNoDocs() {
        float[] queryEmbedding = sparseVector(0, 1.0f);
        String queryVectorStr = vectorConverter.convertToDatabaseColumn(queryEmbedding);

        List<Document> results = documentRepository.findSimilar(queryVectorStr, 3);

        assertThat(results).isEmpty();
    }
}
