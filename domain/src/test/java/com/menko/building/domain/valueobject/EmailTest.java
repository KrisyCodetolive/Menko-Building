package com.menko.building.domain.valueobject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailTest {

    @Test
    void constructor_validEmail_normalizesToLowercase() {
        Email email = new Email("Chef@Menko.COM");
        assertThat(email.value()).isEqualTo("chef@menko.com");
    }

    @Test
    void constructor_validEmailWithPlus_accepted() {
        Email email = new Email("user+tag@menko.com");
        assertThat(email.value()).isEqualTo("user+tag@menko.com");
    }

    @Test
    void constructor_nullValue_throwsIllegalArgument() {
        assertThatThrownBy(() -> new Email(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vide");
    }

    @Test
    void constructor_blankValue_throwsIllegalArgument() {
        assertThatThrownBy(() -> new Email("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vide");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "notanemail",
            "@nodomain.com",
            "user@",
            "user@.com",
            "user @domain.com",
            "user@domain",
            ""
    })
    void constructor_invalidFormat_throwsIllegalArgument(String value) {
        assertThatThrownBy(() -> new Email(value))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void equals_sameValue_isEqual() {
        assertThat(new Email("user@menko.com")).isEqualTo(new Email("user@menko.com"));
    }

    @Test
    void equals_differentCase_isEqualAfterNormalization() {
        assertThat(new Email("USER@MENKO.COM")).isEqualTo(new Email("user@menko.com"));
    }

    @Test
    void toString_returnsValue() {
        assertThat(new Email("user@menko.com").toString()).isEqualTo("user@menko.com");
    }
}
