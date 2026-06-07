package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.StatutLivraison;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BonLivraisonTest {

    private BonLivraison bonWithStatut(StatutLivraison statut) {
        return BonLivraison.builder()
                .id(1L).projectId(10L).fournisseurId(5L)
                .numero("BL-001").dateLivraisonPrevue(LocalDate.now().plusDays(7))
                .statut(statut).notes("RAS")
                .createdBy(1L).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    // ===== isModifiable =====

    @Test
    void isModifiable_planifiee_returnsTrue() {
        assertThat(bonWithStatut(StatutLivraison.PLANIFIEE).isModifiable()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = StatutLivraison.class, names = {"LIVREE", "PARTIELLE", "ANNULEE"})
    void isModifiable_nonPlanifiee_returnsFalse(StatutLivraison statut) {
        assertThat(bonWithStatut(statut).isModifiable()).isFalse();
    }

    // ===== canTransitionTo =====

    @Test
    void canTransitionTo_planifieeToLivree_isTrue() {
        assertThat(bonWithStatut(StatutLivraison.PLANIFIEE).canTransitionTo(StatutLivraison.LIVREE)).isTrue();
    }

    @Test
    void canTransitionTo_planifieeToPartielle_isTrue() {
        assertThat(bonWithStatut(StatutLivraison.PLANIFIEE).canTransitionTo(StatutLivraison.PARTIELLE)).isTrue();
    }

    @Test
    void canTransitionTo_planifieeToAnnulee_isTrue() {
        assertThat(bonWithStatut(StatutLivraison.PLANIFIEE).canTransitionTo(StatutLivraison.ANNULEE)).isTrue();
    }

    @Test
    void canTransitionTo_planifeeToPlanifiee_isFalse() {
        assertThat(bonWithStatut(StatutLivraison.PLANIFIEE).canTransitionTo(StatutLivraison.PLANIFIEE)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = StatutLivraison.class, names = {"LIVREE", "PARTIELLE", "ANNULEE"})
    void canTransitionTo_nonPlanifiee_alwaysFalse(StatutLivraison statut) {
        BonLivraison bon = bonWithStatut(statut);
        for (StatutLivraison target : StatutLivraison.values()) {
            assertThat(bon.canTransitionTo(target)).isFalse();
        }
    }
}
