package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DevisNotFoundException;
import com.menko.building.domain.exception.DevisWorkflowException;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.port.in.DevisCommandUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.DevisRepositoryPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.domain.valueobject.DevisStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DevisUseCaseImplTest {

    @Mock DevisRepositoryPort    devisRepository;
    @Mock AuditLogRepositoryPort auditLogRepository;
    @Mock PdfExportPort          pdfExportPort;

    @InjectMocks DevisUseCaseImpl sut;

    private static final Long DEVIS_ID   = 1L;
    private static final Long PROJECT_ID = 10L;

    // ===== createDevis =====

    @Test
    void createDevis_success_computesMontantTtc() {
        when(devisRepository.generateNextDevisNumber()).thenReturn("DEV-001");
        when(devisRepository.save(any())).thenAnswer(inv -> {
            Devis d = inv.getArgument(0);
            return d.toBuilder().id(DEVIS_ID).build();
        });

        Devis result = sut.createDevis(new DevisCommandUseCase.CreateDevisCommand(
                PROJECT_ID, "Client SA", "Travaux",
                new BigDecimal("10000"), new BigDecimal("20"), 1L
        ));

        assertThat(result.getId()).isEqualTo(DEVIS_ID);
        assertThat(result.getStatut()).isEqualTo(DevisStatus.BROUILLON);
        assertThat(result.getMontantTtc()).isEqualByComparingTo("12000.00"); // 10000 * 1.20
        assertThat(result.getDevisNumber()).isEqualTo("DEV-001");
        verify(auditLogRepository).save(any());
    }

    @Test
    void createDevis_noTva_defaultsTo20Percent() {
        when(devisRepository.generateNextDevisNumber()).thenReturn("DEV-002");
        when(devisRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Devis result = sut.createDevis(new DevisCommandUseCase.CreateDevisCommand(
                PROJECT_ID, "Client", "Desc", new BigDecimal("5000"), null, 1L
        ));

        assertThat(result.getMontantTtc()).isEqualByComparingTo("6000.00");
    }

    // ===== updateDevis =====

    @Test
    void updateDevis_brouillon_success_recalculatesTtc() {
        Devis brouillon = buildDevis(DevisStatus.BROUILLON, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(brouillon));
        when(devisRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Devis result = sut.updateDevis(new DevisCommandUseCase.UpdateDevisCommand(
                DEVIS_ID, "Nouveau Client", null, new BigDecimal("15000"), null
        ));

        assertThat(result.getClientName()).isEqualTo("Nouveau Client");
        assertThat(result.getMontantHt()).isEqualByComparingTo("15000");
        assertThat(result.getMontantTtc()).isEqualByComparingTo("18000.00");
    }

    @Test
    void updateDevis_notBrouillon_throwsWorkflowException() {
        Devis envoye = buildDevis(DevisStatus.ENVOYE, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(envoye));

        assertThatThrownBy(() -> sut.updateDevis(new DevisCommandUseCase.UpdateDevisCommand(
                DEVIS_ID, "Client", null, null, null
        ))).isInstanceOf(DevisWorkflowException.class);

        verify(devisRepository, never()).save(any());
    }

    @Test
    void updateDevis_notFound_throwsDevisNotFound() {
        when(devisRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateDevis(new DevisCommandUseCase.UpdateDevisCommand(
                99L, null, null, null, null
        ))).isInstanceOf(DevisNotFoundException.class);
    }

    // ===== updateStatut =====

    @Test
    void updateStatut_brouillonToEnvoye_success() {
        Devis brouillon = buildDevis(DevisStatus.BROUILLON, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(brouillon));
        when(devisRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Devis result = sut.updateStatut(DEVIS_ID, "ENVOYE");

        assertThat(result.getStatut()).isEqualTo(DevisStatus.ENVOYE);
        verify(auditLogRepository).save(any());
    }

    @Test
    void updateStatut_envoyeToValide_success() {
        Devis envoye = buildDevis(DevisStatus.ENVOYE, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(envoye));
        when(devisRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Devis result = sut.updateStatut(DEVIS_ID, "valide");

        assertThat(result.getStatut()).isEqualTo(DevisStatus.VALIDE);
    }

    @Test
    void updateStatut_invalidTransition_throwsWorkflowException() {
        Devis brouillon = buildDevis(DevisStatus.BROUILLON, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(brouillon));

        assertThatThrownBy(() -> sut.updateStatut(DEVIS_ID, "VALIDE"))
                .isInstanceOf(DevisWorkflowException.class);
    }

    @Test
    void updateStatut_unknownStatut_throwsWorkflowException() {
        Devis brouillon = buildDevis(DevisStatus.BROUILLON, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(brouillon));

        assertThatThrownBy(() -> sut.updateStatut(DEVIS_ID, "INCONNU"))
                .isInstanceOf(DevisWorkflowException.class);
    }

    // ===== deleteDevis =====

    @Test
    void deleteDevis_brouillon_success() {
        Devis brouillon = buildDevis(DevisStatus.BROUILLON, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(brouillon));

        sut.deleteDevis(DEVIS_ID);

        verify(devisRepository).deleteById(DEVIS_ID);
    }

    @Test
    void deleteDevis_notBrouillon_throwsWorkflowException() {
        Devis envoye = buildDevis(DevisStatus.ENVOYE, new BigDecimal("10000"), new BigDecimal("20"));
        when(devisRepository.findById(DEVIS_ID)).thenReturn(Optional.of(envoye));

        assertThatThrownBy(() -> sut.deleteDevis(DEVIS_ID))
                .isInstanceOf(DevisWorkflowException.class);

        verify(devisRepository, never()).deleteById(any());
    }

    @Test
    void deleteDevis_notFound_throwsDevisNotFound() {
        when(devisRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteDevis(99L))
                .isInstanceOf(DevisNotFoundException.class);
    }

    // ===== Helper =====

    private Devis buildDevis(DevisStatus statut, BigDecimal montantHt, BigDecimal tva) {
        return Devis.builder()
                .id(DEVIS_ID).devisNumber("DEV-001")
                .projectId(PROJECT_ID).clientName("Client SA")
                .description("Travaux").montantHt(montantHt)
                .tauxTva(tva).montantTtc(montantHt.multiply(BigDecimal.valueOf(1.2)))
                .statut(statut).createdByUserId(1L)
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }
}
