package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.DevisStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class DevisTest {

    private Devis devisWithStatut(DevisStatus statut) {
        return Devis.builder()
                .id(1L).devisNumber("DEV-001")
                .projectId(10L).clientName("Client SA")
                .description("Travaux").montantHt(BigDecimal.valueOf(10000))
                .tauxTva(BigDecimal.valueOf(20)).montantTtc(BigDecimal.valueOf(12000))
                .statut(statut)
                .createdByUserId(1L).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    // ===== BROUILLON transitions =====

    @Test
    void canTransitionTo_brouillonToEnvoye_isTrue() {
        assertThat(devisWithStatut(DevisStatus.BROUILLON).canTransitionTo(DevisStatus.ENVOYE)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = DevisStatus.class, names = {"VALIDE", "REFUSE", "BROUILLON"})
    void canTransitionTo_brouillonToOthers_isFalse(DevisStatus target) {
        assertThat(devisWithStatut(DevisStatus.BROUILLON).canTransitionTo(target)).isFalse();
    }

    // ===== ENVOYE transitions =====

    @Test
    void canTransitionTo_envoyeToValide_isTrue() {
        assertThat(devisWithStatut(DevisStatus.ENVOYE).canTransitionTo(DevisStatus.VALIDE)).isTrue();
    }

    @Test
    void canTransitionTo_envoyeToRefuse_isTrue() {
        assertThat(devisWithStatut(DevisStatus.ENVOYE).canTransitionTo(DevisStatus.REFUSE)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = DevisStatus.class, names = {"BROUILLON", "ENVOYE"})
    void canTransitionTo_envoyeToOthers_isFalse(DevisStatus target) {
        assertThat(devisWithStatut(DevisStatus.ENVOYE).canTransitionTo(target)).isFalse();
    }

    // ===== Terminal states =====

    @ParameterizedTest
    @EnumSource(DevisStatus.class)
    void canTransitionTo_valide_alwaysFalse(DevisStatus target) {
        assertThat(devisWithStatut(DevisStatus.VALIDE).canTransitionTo(target)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(DevisStatus.class)
    void canTransitionTo_refuse_alwaysFalse(DevisStatus target) {
        assertThat(devisWithStatut(DevisStatus.REFUSE).canTransitionTo(target)).isFalse();
    }
}
