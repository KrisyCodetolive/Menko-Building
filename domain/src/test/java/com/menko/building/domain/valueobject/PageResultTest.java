package com.menko.building.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class PageResultTest {

    @Test
    void of_firstPage_isFirstTrue() {
        PageResult<String> result = PageResult.of(List.of("a", "b"), 0, 20, 50L);
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isFalse();
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.totalElements()).isEqualTo(50L);
    }

    @Test
    void of_lastPage_isLastTrue() {
        PageResult<String> result = PageResult.of(List.of("x"), 2, 20, 50L);
        assertThat(result.last()).isTrue();
        assertThat(result.first()).isFalse();
    }

    @Test
    void of_singlePage_isBothFirstAndLast() {
        PageResult<String> result = PageResult.of(List.of("x"), 0, 20, 5L);
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isTrue();
        assertThat(result.totalPages()).isEqualTo(1);
    }

    @Test
    void of_zeroElements_returnsZeroPages() {
        PageResult<String> result = PageResult.of(List.of(), 0, 20, 0L);
        assertThat(result.totalPages()).isZero();
        assertThat(result.last()).isTrue();
    }

    @Test
    void empty_returnsEmptyResult() {
        PageResult<Integer> result = PageResult.empty(0, 20);
        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.first()).isTrue();
        assertThat(result.last()).isTrue();
    }
}
