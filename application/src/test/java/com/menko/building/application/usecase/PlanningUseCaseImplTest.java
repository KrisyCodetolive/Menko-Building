package com.menko.building.application.usecase;

import com.menko.building.domain.exception.PlanningPhaseNotFoundException;
import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.domain.port.in.PlanningCommandUseCase;
import com.menko.building.domain.port.out.PlanningPhaseRepositoryPort;
import com.menko.building.domain.valueobject.PhaseType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanningUseCaseImplTest {

    @Mock PlanningPhaseRepositoryPort phaseRepository;

    @InjectMocks PlanningUseCaseImpl sut;

    private static final Long PHASE_ID   = 1L;
    private static final Long PROJECT_ID = 10L;

    // ===== createPhase =====

    @Test
    void createPhase_success_setsAvancementToZero() {
        when(phaseRepository.save(any())).thenAnswer(inv -> {
            PlanningPhase p = inv.getArgument(0);
            return p.toBuilder().id(PHASE_ID).build();
        });

        PlanningPhase result = sut.createPhase(new PlanningCommandUseCase.CreatePhaseCommand(
                PROJECT_ID, "Fondations", PhaseType.GROS_OEUVRE,
                LocalDate.now(), LocalDate.now().plusDays(30),
                2L, "Phase de fondation", 1
        ));

        assertThat(result.getId()).isEqualTo(PHASE_ID);
        assertThat(result.getAvancement()).isZero();
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getType()).isEqualTo(PhaseType.GROS_OEUVRE);
    }

    @Test
    void createPhase_setsTimestamps() {
        when(phaseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PlanningPhase result = sut.createPhase(new PlanningCommandUseCase.CreatePhaseCommand(
                PROJECT_ID, "Gros œuvre", PhaseType.GROS_OEUVRE,
                LocalDate.now(), LocalDate.now().plusDays(60),
                null, null, 1
        ));

        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
    }

    // ===== updateAvancement =====

    @ParameterizedTest
    @CsvSource({
            "50, 50",   // normal
            "0, 0",     // lower bound
            "100, 100", // upper bound
            "-10, 0",   // below 0 → clamped to 0
            "110, 100"  // above 100 → clamped to 100
    })
    void updateAvancement_clampsToZeroTo100(int input, int expected) {
        PlanningPhase existing = buildPhase(30);
        when(phaseRepository.findById(PHASE_ID)).thenReturn(Optional.of(existing));
        when(phaseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PlanningPhase result = sut.updateAvancement(
                new PlanningCommandUseCase.UpdateAvancementCommand(PHASE_ID, input)
        );

        assertThat(result.getAvancement()).isEqualTo(expected);
    }

    @Test
    void updateAvancement_phaseNotFound_throwsNotFound() {
        when(phaseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateAvancement(
                new PlanningCommandUseCase.UpdateAvancementCommand(99L, 50)
        )).isInstanceOf(PlanningPhaseNotFoundException.class);
    }

    // ===== updatePhase =====

    @Test
    void updatePhase_success_updatesProvidedFields() {
        PlanningPhase existing = buildPhase(20);
        when(phaseRepository.findById(PHASE_ID)).thenReturn(Optional.of(existing));
        when(phaseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PlanningPhase result = sut.updatePhase(new PlanningCommandUseCase.UpdatePhaseCommand(
                PHASE_ID, "Nouveau nom", null,
                null, LocalDate.now().plusDays(45),
                null, 3L, "Mise à jour", 2
        ));

        assertThat(result.getNom()).isEqualTo("Nouveau nom");
        assertThat(result.getDateFinPrevue()).isEqualTo(LocalDate.now().plusDays(45));
        assertThat(result.getResponsableId()).isEqualTo(3L);
    }

    @Test
    void updatePhase_notFound_throwsNotFound() {
        when(phaseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updatePhase(new PlanningCommandUseCase.UpdatePhaseCommand(
                99L, null, null, null, null, null, null, null, 0
        ))).isInstanceOf(PlanningPhaseNotFoundException.class);
    }

    // ===== deletePhase =====

    @Test
    void deletePhase_success_callsDeleteById() {
        when(phaseRepository.findById(PHASE_ID)).thenReturn(Optional.of(buildPhase(0)));

        sut.deletePhase(PHASE_ID);

        verify(phaseRepository).deleteById(PHASE_ID);
    }

    @Test
    void deletePhase_notFound_throwsNotFound() {
        when(phaseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deletePhase(99L))
                .isInstanceOf(PlanningPhaseNotFoundException.class);

        verify(phaseRepository, never()).deleteById(any());
    }

    // ===== getProjectPlanning =====

    @Test
    void getProjectPlanning_delegatesToRepository() {
        List<PlanningPhase> phases = List.of(buildPhase(50));
        when(phaseRepository.findByProjectId(PROJECT_ID)).thenReturn(phases);

        List<PlanningPhase> result = sut.getProjectPlanning(PROJECT_ID);

        assertThat(result).isSameAs(phases);
    }

    // ===== Helper =====

    private PlanningPhase buildPhase(int avancement) {
        return PlanningPhase.builder()
                .id(PHASE_ID).projectId(PROJECT_ID).nom("Fondations")
                .type(PhaseType.GROS_OEUVRE)
                .dateDebut(LocalDate.now().minusDays(10))
                .dateFinPrevue(LocalDate.now().plusDays(20))
                .avancement(avancement).ordre(1)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
