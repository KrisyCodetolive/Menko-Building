package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DQENotFoundException;
import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.port.in.DQECommandUseCase;
import com.menko.building.domain.port.out.DQEVersionRepositoryPort;
import com.menko.building.domain.port.out.ExcelExportPort;
import com.menko.building.domain.port.out.ExcelImportPort;
import com.menko.building.domain.port.out.LigneDQERepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DQEUseCaseImplTest {

    @Mock DQEVersionRepositoryPort dqeVersionRepository;
    @Mock LigneDQERepositoryPort   ligneRepository;
    @Mock ExcelExportPort          excelExportPort;
    @Mock ExcelImportPort          excelImportPort;

    @InjectMocks DQEUseCaseImpl sut;

    private static final Long VERSION_ID = 1L;
    private static final Long PROJECT_ID = 10L;

    // ===== createOrRevise =====

    @Test
    void createOrRevise_success_setsVersionNumberAndIsCurrent() {
        when(dqeVersionRepository.getNextVersionNumber(PROJECT_ID)).thenReturn(2);
        when(dqeVersionRepository.save(any())).thenAnswer(inv -> {
            DQEVersion v = inv.getArgument(0);
            return v.toBuilder().id(VERSION_ID).build();
        });

        DQEVersion result = sut.createOrRevise(new DQECommandUseCase.CreateDQECommand(
                PROJECT_ID, "Révision 2", 1L
        ));

        assertThat(result.getVersionNumber()).isEqualTo(2);
        assertThat(result.isCurrent()).isTrue();
        assertThat(result.getBudgetTotal()).isEqualByComparingTo("0");
        verify(dqeVersionRepository).deactivatePreviousVersions(PROJECT_ID);
    }

    // ===== addLigne =====

    @Test
    void addLigne_success_computesCoutTotal() {
        DQEVersion version = buildVersion(List.of());
        LigneDQE savedLigne = buildLigne(100L, new BigDecimal("10"), new BigDecimal("150"));
        DQEVersion versionWithLigne = version.toBuilder().lignes(List.of(savedLigne)).build();

        when(dqeVersionRepository.findById(VERSION_ID))
                .thenReturn(Optional.of(version))
                .thenReturn(Optional.of(versionWithLigne));
        when(ligneRepository.save(any())).thenReturn(savedLigne);
        when(dqeVersionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LigneDQE result = sut.addLigne(new DQECommandUseCase.AddLigneCommand(
                VERSION_ID, "MAT-001", "Béton B25",
                new BigDecimal("10"), "M3", new BigDecimal("150"), 1
        ));

        assertThat(result.getCoutTotal()).isEqualByComparingTo("1500.00");
        verify(dqeVersionRepository).save(argThat(v ->
                v.getBudgetTotal().compareTo(new BigDecimal("1500.00")) == 0
        ));
    }

    @Test
    void addLigne_versionNotFound_throwsDQENotFound() {
        when(dqeVersionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.addLigne(new DQECommandUseCase.AddLigneCommand(
                99L, "R", "D", BigDecimal.ONE, "M3", BigDecimal.ONE, 1
        ))).isInstanceOf(DQENotFoundException.class);
    }

    @Test
    void addLigne_invalidUnite_throwsIllegalArgument() {
        DQEVersion version = buildVersion(List.of());
        when(dqeVersionRepository.findById(VERSION_ID)).thenReturn(Optional.of(version));

        assertThatThrownBy(() -> sut.addLigne(new DQECommandUseCase.AddLigneCommand(
                VERSION_ID, "R", "D", BigDecimal.ONE, "INVALID_UNIT", BigDecimal.ONE, 1
        ))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unité invalide");
    }

    // ===== updateLigne =====

    @Test
    void updateLigne_success_recalculatesCoutTotal() {
        LigneDQE existing = buildLigne(100L, new BigDecimal("10"), new BigDecimal("150"));
        DQEVersion version = buildVersion(List.of(existing));

        when(ligneRepository.findById(100L)).thenReturn(Optional.of(existing));
        when(ligneRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(dqeVersionRepository.findById(VERSION_ID)).thenReturn(Optional.of(version));
        when(dqeVersionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LigneDQE result = sut.updateLigne(new DQECommandUseCase.UpdateLigneCommand(
                100L, null, null, new BigDecimal("20"), null, new BigDecimal("200"), 1
        ));

        assertThat(result.getCoutTotal()).isEqualByComparingTo("4000.00"); // 20 * 200
    }

    @Test
    void updateLigne_notFound_throwsDQENotFound() {
        when(ligneRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateLigne(new DQECommandUseCase.UpdateLigneCommand(
                99L, null, null, null, null, null, 0
        ))).isInstanceOf(DQENotFoundException.class);
    }

    // ===== deleteLigne =====

    @Test
    void deleteLigne_success_recalculatesBudget() {
        LigneDQE existing = buildLigne(100L, new BigDecimal("10"), new BigDecimal("150"));
        DQEVersion versionAfterDelete = buildVersion(List.of());

        when(ligneRepository.findById(100L)).thenReturn(Optional.of(existing));
        when(dqeVersionRepository.findById(VERSION_ID)).thenReturn(Optional.of(versionAfterDelete));
        when(dqeVersionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        sut.deleteLigne(100L);

        verify(ligneRepository).deleteById(100L);
        verify(dqeVersionRepository).save(argThat(v ->
                v.getBudgetTotal().compareTo(BigDecimal.ZERO) == 0
        ));
    }

    @Test
    void deleteLigne_notFound_throwsDQENotFound() {
        when(ligneRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteLigne(99L))
                .isInstanceOf(DQENotFoundException.class);

        verify(ligneRepository, never()).deleteById(any());
    }

    // ===== getCurrentDQE =====

    @Test
    void getCurrentDQE_notFound_throwsDQENotFound() {
        when(dqeVersionRepository.findCurrentByProjectId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getCurrentDQE(99L))
                .isInstanceOf(DQENotFoundException.class);
    }

    // ===== Helpers =====

    private DQEVersion buildVersion(List<LigneDQE> lignes) {
        return DQEVersion.builder()
                .id(VERSION_ID).projectId(PROJECT_ID)
                .versionNumber(1).budgetTotal(BigDecimal.ZERO)
                .notes("v1").isCurrent(true).createdByUserId(1L)
                .createdAt(Instant.now()).lignes(lignes)
                .build();
    }

    private LigneDQE buildLigne(Long id, BigDecimal quantite, BigDecimal pu) {
        return LigneDQE.builder()
                .id(id).dqeVersionId(VERSION_ID).projectId(PROJECT_ID)
                .reference("MAT-001").description("Béton")
                .quantiteEstimee(quantite).unite(Unite.M3)
                .prixUnitaire(pu).coutTotal(quantite.multiply(pu))
                .ordre(1).createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
