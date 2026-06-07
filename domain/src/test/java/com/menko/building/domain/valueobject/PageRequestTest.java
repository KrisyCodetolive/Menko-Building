package com.menko.building.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class PageRequestTest {

    @Test
    void of_validPageAndSize_createsPageRequest() {
        PageRequest pr = PageRequest.of(0, 20);
        assertThat(pr.page()).isZero();
        assertThat(pr.size()).isEqualTo(20);
        assertThat(pr.sortBy()).isEqualTo("createdAt");
        assertThat(pr.sortDirection()).isEqualTo("DESC");
    }

    @Test
    void ofDefault_returnsDefaultValues() {
        PageRequest pr = PageRequest.ofDefault();
        assertThat(pr.page()).isZero();
        assertThat(pr.size()).isEqualTo(PageRequest.DEFAULT_SIZE);
    }

    @Test
    void constructor_negativePage_throwsException() {
        assertThatThrownBy(() -> new PageRequest(-1, 10, "createdAt", "DESC"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("page");
    }

    @Test
    void constructor_zeroSize_throwsException() {
        assertThatThrownBy(() -> new PageRequest(0, 0, "createdAt", "DESC"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("taille");
    }

    @Test
    void constructor_sizeExceedsMax_throwsException() {
        assertThatThrownBy(() -> new PageRequest(0, PageRequest.MAX_SIZE + 1, "createdAt", "DESC"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("taille");
    }

    @Test
    void constructor_maxSize_succeeds() {
        assertThatCode(() -> new PageRequest(0, PageRequest.MAX_SIZE, "name", "ASC"))
                .doesNotThrowAnyException();
    }
}
