package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DevisNotFoundException;
import com.menko.building.domain.exception.DevisWorkflowException;
import com.menko.building.domain.exception.FactureNotFoundException;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;
import com.menko.building.domain.port.in.FactureCommandUseCase.AddPaiementCommand;
import com.menko.building.domain.port.in.FactureQueryUseCase.FactureFilter;
import com.menko.building.domain.port.out.*;
import com.menko.building.domain.valueobject.DevisStatus;
import com.menko.building.domain.valueobject.FactureStatus;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FactureUseCaseImplTest {

    @Mock FactureRepositoryPort  factureRepository;
    @Mock DevisRepositoryPort    devisRepository;
    @Mock PaiementRepositoryPort paiementRepository;
    @Mock AuditLogRepositoryPort auditLogRepository;
    @Mock PdfExportPort          pdfExportPort;

    @InjectMocks FactureUseCaseImpl sut;

    private Devis validatedDevis;
    private Facture savedFacture;

    @BeforeEach
    void setUp() {
        validatedDevis = Devis.builder()
                .id(10L).devisNumber("DEV-001").projectId(1L)
                .clientName("Client A").montantHt(new BigDecimal("1000.00"))
                .tauxTva(new BigDecimal("0.20")).montantTtc(new BigDecimal("1200.00"))
                .statut(DevisStatus.VALIDE).createdByUserId(1L)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();

        savedFacture = Facture.builder()
                .id(1L).factureNumber("FAC-001").devisId(10L).projectId(1L)
                .montantHt(new BigDecimal("1000.00")).tauxTva(new BigDecimal("0.20"))
                .montantTtc(new BigDecimal("1200.00")).statutPaiement(FactureStatus.ATTENTE)
                .createdByUserId(1L).createdAt(Instant.now()).build();
    }

    @Test
    void createFromDevis_validatedDevis_createsFacture() {
        when(devisRepository.findById(10L)).thenReturn(Optional.of(validatedDevis));
        when(factureRepository.existsByDevisId(10L)).thenReturn(false);
        when(factureRepository.generateNextFactureNumber()).thenReturn("FAC-001");
        when(factureRepository.save(any())).thenReturn(savedFacture);

        Facture result = sut.createFromDevis(10L, 1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatutPaiement()).isEqualTo(FactureStatus.ATTENTE);
        verify(auditLogRepository).save(any());
    }

    @Test
    void createFromDevis_devisNotFound_throwsException() {
        when(devisRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.createFromDevis(99L, 1L))
                .isInstanceOf(DevisNotFoundException.class);
    }

    @Test
    void createFromDevis_devisNotValidated_throwsWorkflowException() {
        Devis brouillon = validatedDevis.toBuilder().statut(DevisStatus.BROUILLON).build();
        when(devisRepository.findById(10L)).thenReturn(Optional.of(brouillon));

        assertThatThrownBy(() -> sut.createFromDevis(10L, 1L))
                .isInstanceOf(DevisWorkflowException.class);
    }

    @Test
    void createFromDevis_factureAlreadyExists_throwsIllegalState() {
        when(devisRepository.findById(10L)).thenReturn(Optional.of(validatedDevis));
        when(factureRepository.existsByDevisId(10L)).thenReturn(true);

        assertThatThrownBy(() -> sut.createFromDevis(10L, 1L))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void addPaiement_partialPayment_setsPartielStatus() {
        when(factureRepository.findById(1L)).thenReturn(Optional.of(savedFacture));
        Paiement saved = Paiement.builder().id(1L).factureId(1L)
                .montant(new BigDecimal("500.00")).createdAt(Instant.now()).build();
        when(paiementRepository.save(any())).thenReturn(saved);
        when(paiementRepository.sumMontantByFactureId(1L)).thenReturn(new BigDecimal("500.00"));

        AddPaiementCommand cmd = new AddPaiementCommand(1L, new BigDecimal("500.00"),
                LocalDate.now(), "REF-001", 1L);
        Paiement result = sut.addPaiement(cmd);

        assertThat(result.getMontant()).isEqualByComparingTo("500.00");
        verify(factureRepository).save(argThat(f -> f.getStatutPaiement() == FactureStatus.PARTIEL));
    }

    @Test
    void addPaiement_fullPayment_setsPayeStatus() {
        when(factureRepository.findById(1L)).thenReturn(Optional.of(savedFacture));
        when(paiementRepository.save(any())).thenReturn(
                Paiement.builder().id(1L).factureId(1L).montant(new BigDecimal("1200.00"))
                        .createdAt(Instant.now()).build());
        when(paiementRepository.sumMontantByFactureId(1L)).thenReturn(new BigDecimal("1200.00"));

        sut.addPaiement(new AddPaiementCommand(1L, new BigDecimal("1200.00"), LocalDate.now(), "REF-002", 1L));

        verify(factureRepository).save(argThat(f -> f.getStatutPaiement() == FactureStatus.PAYE));
    }

    @Test
    void addPaiement_alreadyPaid_throwsIllegalState() {
        Facture paid = savedFacture.toBuilder().statutPaiement(FactureStatus.PAYE).build();
        when(factureRepository.findById(1L)).thenReturn(Optional.of(paid));

        assertThatThrownBy(() -> sut.addPaiement(
                new AddPaiementCommand(1L, new BigDecimal("100"), LocalDate.now(), "REF", 1L)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void getFactureById_notFound_throwsException() {
        when(factureRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getFactureById(99L))
                .isInstanceOf(FactureNotFoundException.class);
    }

    @Test
    void listFactures_delegatesToRepository() {
        PageResult<Facture> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(factureRepository.findAll(any(), any())).thenReturn(page);

        PageResult<Facture> result = sut.listFactures(new FactureFilter(1L, null, null), PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void getPaiementsByFacture_notFound_throwsException() {
        when(factureRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getPaiementsByFacture(99L))
                .isInstanceOf(FactureNotFoundException.class);
    }

    @Test
    void getPaiementsByFacture_found_returnsList() {
        when(factureRepository.findById(1L)).thenReturn(Optional.of(savedFacture));
        when(paiementRepository.findByFactureId(1L)).thenReturn(List.of());

        List<Paiement> result = sut.getPaiementsByFacture(1L);

        assertThat(result).isEmpty();
    }

    @Test
    void exportToPdf_notFound_throwsException() {
        when(factureRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.exportToPdf(99L, "Projet", "Paris"))
                .isInstanceOf(FactureNotFoundException.class);
    }

    @Test
    void exportToPdf_validFacture_returnsPdfBytes() {
        when(factureRepository.findById(1L)).thenReturn(Optional.of(savedFacture));
        when(devisRepository.findById(10L)).thenReturn(Optional.of(validatedDevis));
        when(pdfExportPort.generateFacturePdf(any())).thenReturn(new byte[]{1, 2, 3});

        byte[] pdf = sut.exportToPdf(1L, "Projet X", "Paris");

        assertThat(pdf).hasSize(3);
    }
}
