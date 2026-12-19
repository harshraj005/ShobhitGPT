package com.chatbot.service;

/**
 * Service for generating vector embeddings from text.
 * Defined as an interface so it can be mocked in tests via standard
 * subclass-based proxying (works on all JVMs including Java 24),
 * avoiding Mockito's byte-buddy inline retransformation which fails
 * on Java 17+ module integrity restrictions.
 */
public interface EmbeddingService {
    float[] embed(String text);
}
