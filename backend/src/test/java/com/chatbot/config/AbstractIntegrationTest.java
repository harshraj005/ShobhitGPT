package com.chatbot.config;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base class for integration tests.
 *
 * Uses the existing docker-compose services (postgres:5432, redis:6379)
 * running on localhost rather than spinning up Testcontainers.
 *
 * This avoids the docker-java API version incompatibility with Docker Engine 26+
 * (docker-java defaults to API 1.32; Docker Engine 29 requires >= 1.40).
 *
 * To run these tests, ensure docker-compose is up:
 *   docker compose up -d postgres redis
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Point to the docker-compose postgres instance
        registry.add("spring.datasource.url",
                () -> "jdbc:postgresql://localhost:5432/chatbot");
        registry.add("spring.datasource.username", () -> "chatbot");
        // Reads DB_PASSWORD from the environment (same as the app does)
        registry.add("spring.datasource.password",
                () -> System.getenv("DB_PASSWORD") != null
                        ? System.getenv("DB_PASSWORD")
                        : "changeme");

        // Flyway — same datasource
        registry.add("spring.flyway.url",
                () -> "jdbc:postgresql://localhost:5432/chatbot");
        registry.add("spring.flyway.user", () -> "chatbot");
        registry.add("spring.flyway.password",
                () -> System.getenv("DB_PASSWORD") != null
                        ? System.getenv("DB_PASSWORD")
                        : "changeme");

        // Point to the docker-compose redis instance
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("spring.data.redis.port", () -> "6379");
        registry.add("spring.data.redis.password",
                () -> System.getenv("REDIS_PASSWORD") != null
                        ? System.getenv("REDIS_PASSWORD")
                        : "changeme");

        // Disable Ollama / N8n — not needed for DB/repository tests
        registry.add("ollama.url", () -> "http://localhost:19999");
        registry.add("n8n.webhook.url", () -> "http://localhost:19999");
    }
}
