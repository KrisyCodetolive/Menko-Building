package com.menko.building.infrastructure.security;

import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.valueobject.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    // 32+ chars mandatory
    private static final String VALID_SECRET = "menko-building-super-secret-key-2025";

    private JwtTokenProvider sut;

    @BeforeEach
    void setUp() {
        sut = new JwtTokenProvider(new JwtProperties(VALID_SECRET, 900_000L)); // 15 min
    }

    // ===== generateAccessToken =====

    @Test
    void generateAccessToken_returnsNonBlankToken() {
        assertThat(sut.generateAccessToken(buildUser(1L, "CHEF_CHANTIER"))).isNotBlank();
    }

    @Test
    void generateAccessToken_tokenIsValid() {
        String token = sut.generateAccessToken(buildUser(1L, "CHEF_CHANTIER"));
        assertThat(sut.isAccessTokenValid(token)).isTrue();
    }

    @Test
    void generateAccessToken_embedsUserId() {
        String token = sut.generateAccessToken(buildUser(42L, "ADMIN"));
        assertThat(sut.extractUserIdFromToken(token)).isEqualTo(42L);
    }

    @Test
    void generateAccessToken_userWithoutRole_doesNotThrow() {
        User noRole = User.builder()
                .id(5L).email(new Email("norole@menko.fr")).passwordHash("h")
                .firstName("A").lastName("B").active(true).failedLoginCount(0)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
        assertThat(sut.generateAccessToken(noRole)).isNotBlank();
    }

    // ===== isAccessTokenValid =====

    @Test
    void isAccessTokenValid_expiredToken_returnsFalse() {
        JwtTokenProvider expired = new JwtTokenProvider(new JwtProperties(VALID_SECRET, -1L));
        String token = expired.generateAccessToken(buildUser(1L, "ADMIN"));
        assertThat(sut.isAccessTokenValid(token)).isFalse();
    }

    @Test
    void isAccessTokenValid_tamperedToken_returnsFalse() {
        assertThat(sut.isAccessTokenValid("tampered.jwt.token")).isFalse();
    }

    @Test
    void isAccessTokenValid_nullToken_returnsFalse() {
        assertThat(sut.isAccessTokenValid(null)).isFalse();
    }

    @Test
    void isAccessTokenValid_emptyToken_returnsFalse() {
        assertThat(sut.isAccessTokenValid("")).isFalse();
    }

    // ===== extractUserIdFromToken =====

    @Test
    void extractUserIdFromToken_invalidToken_returnsNull() {
        assertThat(sut.extractUserIdFromToken("not-a-jwt")).isNull();
    }

    // ===== generateRefreshToken =====

    @Test
    void generateRefreshToken_isBase64UrlWithoutPadding() {
        String token = sut.generateRefreshToken();
        assertThat(token).isNotBlank()
                .doesNotContain("+", "/", "=");
        // 48 bytes → 64 base64url chars (no padding)
        assertThat(token).hasSize(64);
    }

    @Test
    void generateRefreshToken_twoCallsAreDifferent() {
        assertThat(sut.generateRefreshToken()).isNotEqualTo(sut.generateRefreshToken());
    }

    // ===== generatePasswordResetToken =====

    @Test
    void generatePasswordResetToken_isBase64UrlWithoutPadding() {
        String token = sut.generatePasswordResetToken();
        assertThat(token).isNotBlank().doesNotContain("+", "/", "=");
    }

    // ===== secret too short =====

    @Test
    void generateAccessToken_secretTooShort_throwsIllegalState() {
        JwtTokenProvider shortSecret = new JwtTokenProvider(new JwtProperties("short", 900_000L));
        assertThatThrownBy(() -> shortSecret.generateAccessToken(buildUser(1L, "ADMIN")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 caractères");
    }

    // ===== helper =====

    private User buildUser(Long id, String roleName) {
        Role role = Role.builder()
                .id(1L).name(roleName).description("").permissions(Set.of())
                .build();
        return User.builder()
                .id(id).email(new Email("user@menko.fr")).passwordHash("hash")
                .firstName("Test").lastName("User").role(role)
                .active(true).failedLoginCount(0)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
