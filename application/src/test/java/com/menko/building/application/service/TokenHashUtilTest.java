package com.menko.building.application.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class TokenHashUtilTest {

    @Test
    void sha256_knownInput_returnsExpectedHash() {
        String result = TokenHashUtil.sha256("hello");
        // SHA-256 of "hello"
        assertThat(result).isEqualTo("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824");
    }

    @Test
    void sha256_emptyString_returnsExpectedHash() {
        String result = TokenHashUtil.sha256("");
        assertThat(result).isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    }

    @Test
    void sha256_sameInput_returnsSameHash() {
        String h1 = TokenHashUtil.sha256("my-token-xyz");
        String h2 = TokenHashUtil.sha256("my-token-xyz");

        assertThat(h1).isEqualTo(h2);
    }

    @Test
    void sha256_differentInputs_returnsDifferentHashes() {
        String h1 = TokenHashUtil.sha256("token-a");
        String h2 = TokenHashUtil.sha256("token-b");

        assertThat(h1).isNotEqualTo(h2);
    }

    @Test
    void sha256_returnsLowercaseHex64Chars() {
        String result = TokenHashUtil.sha256("test");

        assertThat(result).hasSize(64);
        assertThat(result).matches("[0-9a-f]+");
    }
}
