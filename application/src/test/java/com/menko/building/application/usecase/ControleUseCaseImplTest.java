package com.menko.building.application.usecase;

import com.menko.building.domain.exception.ControleNotFoundException;
import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.port.in.ControleCommandUseCase.CreateControleCommand;
import com.menko.building.domain.port.in.ControleCommandUseCase.UpdateControleCommand;
import com.menko.building.domain.port.out.ControleMateriauRepositoryPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.domain.valueobject.ControleStatut;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ControleUseCaseImplTest {

    @Mock ControleMateriauRepositoryPort controleRepository;
    @Mock PdfExportPort                  pdfExportPort;

    @InjectMocks ControleUseCaseImpl sut;

    private ControleMateriau existingControle;

    @BeforeEach
    void setUp() {
        existingControle = ControleMateriau.builder()
                .id(1L).projectId(1L).materiauId(10L).controleurId(5L)
                .typeMateriau("Béton").dateControle(LocalDate.now())
                .observations("RAS").statut(ControleStatut.EN_ATTENTE)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void createControle_withNullStatut_defaultsToEnAttente() {
        when(controleRepository.save(any())).thenReturn(existingControle);

        CreateControleCommand cmd = new CreateControleCommand(
                1L, 10L, 5L, "Béton", LocalDate.now(), "RAS", null);
        ControleMateriau result = sut.createControle(cmd);

        assertThat(result.getStatut()).isEqualTo(ControleStatut.EN_ATTENTE);
    }

    @Test
    void createControle_withExplicitStatut_usesProvided() {
        ControleMateriau conforme = existingControle.toBuilder().statut(ControleStatut.CONFORME).build();
        when(controleRepository.save(any())).thenReturn(conforme);

        CreateControleCommand cmd = new CreateControleCommand(
                1L, 10L, 5L, "Béton", LocalDate.now(), "OK", ControleStatut.CONFORME);
        ControleMateriau result = sut.createControle(cmd);

        assertThat(result.getStatut()).isEqualTo(ControleStatut.CONFORME);
    }

    @Test
    void updateControle_existingControle_updatesFields() {
        when(controleRepository.findById(1L)).thenReturn(Optional.of(existingControle));
        ControleMateriau updated = existingControle.toBuilder().statut(ControleStatut.CONFORME).build();
        when(controleRepository.save(any())).thenReturn(updated);

        UpdateControleCommand cmd = new UpdateControleCommand(
                1L, null, null, "Conforme après vérification", ControleStatut.CONFORME);
        ControleMateriau result = sut.updateControle(cmd);

        assertThat(result.getStatut()).isEqualTo(ControleStatut.CONFORME);
    }

    @Test
    void updateControle_notFound_throwsException() {
        when(controleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateControle(
                new UpdateControleCommand(99L, null, null, null, null)))
                .isInstanceOf(ControleNotFoundException.class);
    }

    @Test
    void getProjectControles_delegatesToRepository() {
        when(controleRepository.findByProjectId(1L)).thenReturn(List.of(existingControle));

        List<ControleMateriau> result = sut.getProjectControles(1L);

        assertThat(result).hasSize(1);
    }

    @Test
    void getControleById_existing_returnsControle() {
        when(controleRepository.findById(1L)).thenReturn(Optional.of(existingControle));

        ControleMateriau result = sut.getControleById(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getControleById_notFound_throwsException() {
        when(controleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getControleById(99L))
                .isInstanceOf(ControleNotFoundException.class);
    }

    @Test
    void exportControlePdf_existing_returnsPdfBytes() {
        when(controleRepository.findById(1L)).thenReturn(Optional.of(existingControle));
        when(pdfExportPort.generateControlePdf(any())).thenReturn(new byte[]{1, 2, 3});

        byte[] pdf = sut.exportControlePdf(1L);

        assertThat(pdf).hasSize(3);
    }

    @Test
    void exportControlePdf_notFound_throwsException() {
        when(controleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.exportControlePdf(99L))
                .isInstanceOf(ControleNotFoundException.class);
    }
}
