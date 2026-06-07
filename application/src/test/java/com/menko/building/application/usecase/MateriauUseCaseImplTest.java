package com.menko.building.application.usecase;

import com.menko.building.domain.exception.MateriauNotFoundException;
import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.domain.port.in.MateriauCommandUseCase;
import com.menko.building.domain.port.out.MateriauRepositoryPort;
import com.menko.building.domain.port.out.MateriauUtilisationRepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class MateriauUseCaseImplTest {

    @Mock MateriauRepositoryPort            materiauRepository;
    @Mock MateriauUtilisationRepositoryPort utilisationRepository;

    @InjectMocks MateriauUseCaseImpl sut;

    private static final Long   PROJECT_ID   = 10L;
    private static final Long   MATERIAU_ID  = 1L;
    private static final String REFERENCE    = "MAT-001";

    // ===== createMateriau =====

    @Test
    void createMateriau_success_setsQuantiteRestanteEqualToDeclaree() {
        when(materiauRepository.save(any())).thenAnswer(inv -> {
            Materiau m = inv.getArgument(0);
            return m.toBuilder().id(MATERIAU_ID).build();
        });

        Materiau result = sut.createMateriau(new MateriauCommandUseCase.CreateMateriauCommand(
                PROJECT_ID, REFERENCE, "Béton B25",
                new BigDecimal("100"), Unite.M3, new BigDecimal("10")
        ));

        assertThat(result.getId()).isEqualTo(MATERIAU_ID);
        assertThat(result.getQuantiteRestante()).isEqualByComparingTo("100");
        assertThat(result.getQuantiteDeclaree()).isEqualByComparingTo("100");
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void createMateriau_setsTimestamps() {
        when(materiauRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Materiau result = sut.createMateriau(new MateriauCommandUseCase.CreateMateriauCommand(
                PROJECT_ID, REFERENCE, "Béton", new BigDecimal("50"), Unite.M3, null
        ));

        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
    }

    // ===== updateMateriau =====

    @Test
    void updateMateriau_recalculatesRestante() {
        Materiau existing = buildMateriau(new BigDecimal("100"), new BigDecimal("70"));
        when(materiauRepository.findById(MATERIAU_ID)).thenReturn(Optional.of(existing));
        when(utilisationRepository.sumQuantiteByMateriauId(MATERIAU_ID)).thenReturn(new BigDecimal("40"));
        when(materiauRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Materiau result = sut.updateMateriau(new MateriauCommandUseCase.UpdateMateriauCommand(
                MATERIAU_ID, REFERENCE, null, new BigDecimal("120"), null, new BigDecimal("15")
        ));

        assertThat(result.getQuantiteDeclaree()).isEqualByComparingTo("120");
        assertThat(result.getQuantiteRestante()).isEqualByComparingTo("80"); // 120 - 40
    }

    @Test
    void updateMateriau_notFound_throwsMateriauNotFound() {
        when(materiauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateMateriau(new MateriauCommandUseCase.UpdateMateriauCommand(
                99L, null, null, null, null, null
        ))).isInstanceOf(MateriauNotFoundException.class);
    }

    // ===== deleteMateriau =====

    @Test
    void deleteMateriau_success_callsDeleteById() {
        when(materiauRepository.findById(MATERIAU_ID)).thenReturn(Optional.of(buildMateriau(
                new BigDecimal("100"), new BigDecimal("100")
        )));

        sut.deleteMateriau(MATERIAU_ID);

        verify(materiauRepository).deleteById(MATERIAU_ID);
    }

    @Test
    void deleteMateriau_notFound_throwsMateriauNotFound() {
        when(materiauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteMateriau(99L))
                .isInstanceOf(MateriauNotFoundException.class);

        verify(materiauRepository, never()).deleteById(any());
    }

    // ===== addUtilisation =====

    @Test
    void addUtilisation_success_updatesQuantiteRestante() {
        Materiau existing = buildMateriau(new BigDecimal("100"), new BigDecimal("80"));
        MateriauUtilisation saved = MateriauUtilisation.builder()
                .id(1L).materiauId(MATERIAU_ID).quantite(new BigDecimal("20"))
                .dateUtilisation(LocalDate.now()).enregistrePar(2L).build();

        when(materiauRepository.findById(MATERIAU_ID)).thenReturn(Optional.of(existing));
        when(utilisationRepository.save(any())).thenReturn(saved);
        when(materiauRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MateriauUtilisation result = sut.addUtilisation(new MateriauCommandUseCase.AddUtilisationCommand(
                MATERIAU_ID, new BigDecimal("20"), LocalDate.now(), "Test", 2L
        ));

        assertThat(result.getQuantite()).isEqualByComparingTo("20");
        verify(materiauRepository).save(argThat(m ->
                m.getQuantiteRestante().compareTo(new BigDecimal("60")) == 0 // 80 - 20
        ));
    }

    @Test
    void addUtilisation_materiauNotFound_throwsMateriauNotFound() {
        when(materiauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.addUtilisation(new MateriauCommandUseCase.AddUtilisationCommand(
                99L, new BigDecimal("10"), LocalDate.now(), null, 1L
        ))).isInstanceOf(MateriauNotFoundException.class);
    }

    // ===== getProjectMateriaux =====

    @Test
    void getProjectMateriaux_delegatesToRepository() {
        List<Materiau> expected = List.of(buildMateriau(new BigDecimal("100"), new BigDecimal("80")));
        when(materiauRepository.findByProjectId(PROJECT_ID)).thenReturn(expected);

        List<Materiau> result = sut.getProjectMateriaux(PROJECT_ID);

        assertThat(result).isSameAs(expected);
    }

    // ===== getUtilisations =====

    @Test
    void getUtilisations_materiauNotFound_throwsMateriauNotFound() {
        when(materiauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getUtilisations(99L))
                .isInstanceOf(MateriauNotFoundException.class);
    }

    // ===== Helper =====

    private Materiau buildMateriau(BigDecimal declaree, BigDecimal restante) {
        return Materiau.builder()
                .id(MATERIAU_ID).projectId(PROJECT_ID)
                .reference(REFERENCE).description("Béton B25")
                .quantiteDeclaree(declaree).quantiteRestante(restante)
                .unite(Unite.M3).seuilAlerte(new BigDecimal("10"))
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
