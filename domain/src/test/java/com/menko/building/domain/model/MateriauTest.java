package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Unite;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class MateriauTest {

    private Materiau buildMateriau(BigDecimal declaree, BigDecimal restante, BigDecimal seuil) {
        return Materiau.builder()
                .id(1L).projectId(10L)
                .reference("MAT-001").description("Béton B25")
                .quantiteDeclaree(declaree)
                .quantiteRestante(restante)
                .unite(Unite.M3)
                .seuilAlerte(seuil)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    // ===== isAlertSeuilBas =====

    @Test
    void isAlertSeuilBas_restanteAboveSeuil_returnsFalse() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("50"), new BigDecimal("10"));
        assertThat(m.isAlertSeuilBas()).isFalse();
    }

    @Test
    void isAlertSeuilBas_restanteEqualsSeuil_returnsTrue() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("10"), new BigDecimal("10"));
        assertThat(m.isAlertSeuilBas()).isTrue();
    }

    @Test
    void isAlertSeuilBas_restanteBelowSeuil_returnsTrue() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("5"), new BigDecimal("10"));
        assertThat(m.isAlertSeuilBas()).isTrue();
    }

    @Test
    void isAlertSeuilBas_seuilNull_returnsFalse() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("5"), null);
        assertThat(m.isAlertSeuilBas()).isFalse();
    }

    @Test
    void isAlertSeuilBas_restanteNull_returnsFalse() {
        Materiau m = Materiau.builder()
                .id(1L).projectId(10L).reference("R").description("D")
                .quantiteDeclaree(new BigDecimal("100"))
                .quantiteRestante(null)
                .seuilAlerte(new BigDecimal("10"))
                .unite(Unite.M3)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
        assertThat(m.isAlertSeuilBas()).isFalse();
    }

    // ===== withUtilisation =====

    @Test
    void withUtilisation_reducesRestante() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("80"), new BigDecimal("10"));
        Materiau updated = m.withUtilisation(new BigDecimal("30"));
        assertThat(updated.getQuantiteRestante()).isEqualByComparingTo("50");
        assertThat(updated.getQuantiteDeclaree()).isEqualByComparingTo("100"); // unchanged
    }

    @Test
    void withUtilisation_exactAmount_resultIsZero() {
        Materiau m = buildMateriau(new BigDecimal("50"), new BigDecimal("50"), null);
        Materiau updated = m.withUtilisation(new BigDecimal("50"));
        assertThat(updated.getQuantiteRestante()).isEqualByComparingTo("0");
    }

    @Test
    void withUtilisation_doesNotMutateOriginal() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("80"), null);
        m.withUtilisation(new BigDecimal("30"));
        assertThat(m.getQuantiteRestante()).isEqualByComparingTo("80"); // original unchanged
    }

    // ===== withRestante =====

    @Test
    void withRestante_setsNewValue() {
        Materiau m = buildMateriau(new BigDecimal("100"), new BigDecimal("80"), null);
        Materiau updated = m.withRestante(new BigDecimal("95"));
        assertThat(updated.getQuantiteRestante()).isEqualByComparingTo("95");
    }
}
