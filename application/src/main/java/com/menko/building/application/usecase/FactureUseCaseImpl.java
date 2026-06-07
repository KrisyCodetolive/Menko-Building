package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DevisNotFoundException;
import com.menko.building.domain.exception.DevisWorkflowException;
import com.menko.building.domain.exception.FactureNotFoundException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;
import com.menko.building.domain.port.in.FactureCommandUseCase;
import com.menko.building.domain.port.in.FactureQueryUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.DevisRepositoryPort;
import com.menko.building.domain.port.out.FactureRepositoryPort;
import com.menko.building.domain.port.out.PaiementRepositoryPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.domain.valueobject.DevisStatus;
import com.menko.building.domain.valueobject.FactureStatus;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.UserId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FactureUseCaseImpl implements FactureCommandUseCase, FactureQueryUseCase {

    private final FactureRepositoryPort   factureRepository;
    private final DevisRepositoryPort     devisRepository;
    private final PaiementRepositoryPort  paiementRepository;
    private final AuditLogRepositoryPort  auditLogRepository;
    private final PdfExportPort           pdfExportPort;

    // ===== COMMAND =====

    @Override
    public Facture createFromDevis(Long devisId, Long createdByUserId) {
        Devis devis = devisRepository.findById(devisId)
                .orElseThrow(() -> new DevisNotFoundException(devisId));

        if (devis.getStatut() != DevisStatus.VALIDE) {
            throw new DevisWorkflowException(devis.getStatut().name(), "FACTURE_CREATION");
        }

        if (factureRepository.existsByDevisId(devisId)) {
            throw new IllegalStateException("Une facture existe déjà pour le devis ID : " + devisId);
        }

        String factureNumber = factureRepository.generateNextFactureNumber();

        Facture facture = Facture.builder()
                .factureNumber(factureNumber)
                .devisId(devisId)
                .projectId(devis.getProjectId())
                .montantHt(devis.getMontantHt())
                .tauxTva(devis.getTauxTva())
                .montantTtc(devis.getMontantTtc())
                .statutPaiement(FactureStatus.ATTENTE)
                .createdByUserId(createdByUserId)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        Facture saved = factureRepository.save(facture);

        auditLogRepository.save(AuditEntry.builder()
                .userId(new UserId(createdByUserId))
                .action("FACTURE_CREATED")
                .entityType("Facture")
                .entityId(String.valueOf(saved.getId()))
                .newValue(factureNumber + " from devis " + devis.getDevisNumber())
                .success(true)
                .createdAt(Instant.now())
                .build());

        return saved;
    }

    @Override
    public Paiement addPaiement(AddPaiementCommand command) {
        Facture facture = factureRepository.findById(command.factureId())
                .orElseThrow(() -> new FactureNotFoundException(command.factureId()));

        if (facture.getStatutPaiement() == FactureStatus.PAYE) {
            throw new IllegalStateException("La facture ID " + command.factureId() + " est déjà entièrement payée.");
        }

        Paiement paiement = Paiement.builder()
                .factureId(command.factureId())
                .montant(command.montant())
                .datePaiement(command.datePaiement())
                .reference(command.reference())
                .createdByUserId(command.createdByUserId())
                .createdAt(Instant.now())
                .build();

        Paiement saved = paiementRepository.save(paiement);

        BigDecimal totalPaye = paiementRepository.sumMontantByFactureId(command.factureId());
        FactureStatus newStatut = computeStatutPaiement(totalPaye, facture.getMontantTtc());

        if (newStatut != facture.getStatutPaiement()) {
            factureRepository.save(facture.toBuilder()
                    .statutPaiement(newStatut)
                    .updatedAt(Instant.now())
                    .build());
        }

        return saved;
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public PageResult<Facture> listFactures(FactureFilter filter, PageRequest pageRequest) {
        return factureRepository.findAll(filter, pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public Facture getFactureById(Long id) {
        return factureRepository.findById(id)
                .orElseThrow(() -> new FactureNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Paiement> getPaiementsByFacture(Long factureId) {
        factureRepository.findById(factureId)
                .orElseThrow(() -> new FactureNotFoundException(factureId));
        return paiementRepository.findByFactureId(factureId);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportToPdf(Long factureId, String projectName, String projectLocation) {
        Facture facture = getFactureById(factureId);
        Devis devis = devisRepository.findById(facture.getDevisId())
                .orElseThrow(() -> new DevisNotFoundException(facture.getDevisId()));
        return pdfExportPort.generateFacturePdf(new PdfExportPort.FacturePdfData(
                facture, devis.getDevisNumber(), projectName, projectLocation));
    }

    // ===== Helpers =====

    private FactureStatus computeStatutPaiement(BigDecimal totalPaye, BigDecimal montantTtc) {
        if (totalPaye.compareTo(BigDecimal.ZERO) <= 0) return FactureStatus.ATTENTE;
        if (totalPaye.compareTo(montantTtc) >= 0)      return FactureStatus.PAYE;
        return FactureStatus.PARTIEL;
    }
}
