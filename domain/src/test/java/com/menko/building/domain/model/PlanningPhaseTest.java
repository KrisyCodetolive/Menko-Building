package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.PhaseType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PlanningPhaseTest {

    private PlanningPhase buildPhase(int avancement, LocalDate dateFinPrevue) {
        return PlanningPhase.builder()
                .id(1L).projectId(10L).nom("Fondations")
                .type(PhaseType.GROS_OEUVRE)
                .dateDebut(LocalDate.now().minusDays(30))
                .dateFinPrevue(dateFinPrevue)
                .avancement(avancement)
                .ordre(1)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    // ===== isEnRetard =====

    @Test
    void isEnRetard_avancementBelow100AndDatePast_returnsTrue() {
        PlanningPhase phase = buildPhase(50, LocalDate.now().minusDays(1));
        assertThat(phase.isEnRetard()).isTrue();
    }

    @Test
    void isEnRetard_avancement100_returnsFalse() {
        PlanningPhase phase = buildPhase(100, LocalDate.now().minusDays(1));
        assertThat(phase.isEnRetard()).isFalse();
    }

    @Test
    void isEnRetard_dateFinFuture_returnsFalse() {
        PlanningPhase phase = buildPhase(50, LocalDate.now().plusDays(10));
        assertThat(phase.isEnRetard()).isFalse();
    }

    @Test
    void isEnRetard_dateFinToday_returnsFalse() {
        PlanningPhase phase = buildPhase(50, LocalDate.now());
        assertThat(phase.isEnRetard()).isFalse();
    }

    @Test
    void isEnRetard_dateFinNull_returnsFalse() {
        PlanningPhase phase = buildPhase(50, null);
        assertThat(phase.isEnRetard()).isFalse();
    }
}
