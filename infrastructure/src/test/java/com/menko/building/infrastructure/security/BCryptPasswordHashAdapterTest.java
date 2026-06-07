package com.menko.building.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordHashAdapterTest {

    private final BCryptPasswordHashAdapter sut =
            new BCryptPasswordHashAdapter(new BCryptPasswordEncoder());

    @Test
    void encode_returnsNonNullHash() {
        assertThat(sut.encode("motdepasse")).isNotBlank();
    }

    @Test
    void encode_twoCalls_returnDifferentHashes() {
        // BCrypt uses a random salt each time
        String h1 = sut.encode("motdepasse");
        String h2 = sut.encode("motdepasse");
        assertThat(h1).isNotEqualTo(h2);
    }

    @Test
    void matches_correctPassword_returnsTrue() {
        String hash = sut.encode("menko2025");
        assertThat(sut.matches("menko2025", hash)).isTrue();
    }

    @Test
    void matches_wrongPassword_returnsFalse() {
        String hash = sut.encode("correct");
        assertThat(sut.matches("wrong", hash)).isFalse();
    }
}
