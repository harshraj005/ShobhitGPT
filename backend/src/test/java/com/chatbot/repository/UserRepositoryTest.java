package com.chatbot.repository;

import com.chatbot.config.AbstractIntegrationTest;
import com.chatbot.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional  // each test rolls back automatically — no cleanup needed, no FK issues
class UserRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    // UUID suffix ensures test emails never collide with real production data
    private String uniqueEmail() {
        return "test_" + UUID.randomUUID() + "@shobhit.edu.in";
    }

    @Test
    @DisplayName("Should persist a User and retrieve it by email")
    void shouldSaveAndFindUserByEmail() {
        String email = uniqueEmail();

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("$2a$10$hashed_password_value_for_testing");

        User saved = userRepository.save(user);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getId()).isInstanceOf(UUID.class);

        Optional<User> found = userRepository.findByEmail(email);

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getEmail()).isEqualTo(email);
    }

    @Test
    @DisplayName("Should return empty Optional when email does not exist")
    void shouldReturnEmptyWhenEmailNotFound() {
        Optional<User> found = userRepository.findByEmail("nobody_" + UUID.randomUUID() + "@nowhere.com");
        assertThat(found).isNotPresent();
    }

    @Test
    @DisplayName("Should not allow duplicate emails")
    void shouldEnforceUniqueEmail() {
        String email = uniqueEmail();

        User user1 = new User();
        user1.setEmail(email);
        user1.setPasswordHash("hash1");
        userRepository.saveAndFlush(user1);

        User user2 = new User();
        user2.setEmail(email);
        user2.setPasswordHash("hash2");

        org.junit.jupiter.api.Assertions.assertThrows(
                Exception.class,
                () -> userRepository.saveAndFlush(user2),
                "Expected a constraint violation for duplicate email"
        );
    }
}
