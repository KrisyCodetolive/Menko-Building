package com.menko.building.domain.valueobject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserIdTest {

    @Test
    void constructor_validId_accepted() {
        UserId id = new UserId(42L);
        assertThat(id.value()).isEqualTo(42L);
    }

    @Test
    void constructor_null_throwsIllegalArgument() {
        assertThatThrownBy(() -> new UserId(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positif");
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    void constructor_zeroOrNegative_throwsIllegalArgument(long value) {
        assertThatThrownBy(() -> new UserId(value))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positif");
    }

    @Test
    void equals_sameValue_isEqual() {
        assertThat(new UserId(1L)).isEqualTo(new UserId(1L));
    }

    @Test
    void equals_differentValues_notEqual() {
        assertThat(new UserId(1L)).isNotEqualTo(new UserId(2L));
    }

    @Test
    void toString_returnsStringValue() {
        assertThat(new UserId(7L).toString()).isEqualTo("7");
    }
}
