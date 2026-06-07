package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DevisNotFoundException;
import com.menko.building.domain.exception.DevisWorkflowException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.port.in.DevisCommandUseCase;
import com.menko.building.domain.port.in.DevisQueryUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.DevisRepositoryPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.domain.valueobject.DevisStatus;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.UserId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class DevisUseCaseImpl implements DevisCommandUseCase, DevisQueryUseCase {

    private final DevisRepositoryPort    devisRepository;
    private final AuditLogRepositoryPort auditLogRepository;
    private final PdfExportPort          pdfExportPort;

    // ===== COMMAND =====

    @Override
    public Devis createDevis(CreateDevisCommand command) {
        String devisNumber = devisRepository.generateNextDevisNumber();
        BigDecimal montantTtc = computeTtc(command.montantHt(), command.tauxTva());

        Devis devis = Devis.builder()
                .devisNumber(devisNumber)
                .projectId(command.projectId())
                .clientName(command.clientName())
                .description(command.description())
                .montantHt(command.montantHt())
                .tauxTva(command.tauxTva())
                .montantTtc(montantTtc)
                .statut(DevisStatus.BROUILLON)
                .createdByUserId(command.createdByUserId())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        Devis saved = devisRepository.save(devis);

        try {
            auditLogRepository.save(AuditEntry.builder()
                    .userId(new UserId(command.createdByUserId()))
                    .action("DEVIS_CREATED")
                    .entityType("Devis")
                    .entityId(String.valueOf(saved.getId()))
                    .success(true)
                    .createdAt(Instant.now())
                    .build());
        } catch (Exception ignored) {
        }

        return saved;
    }

    @Override
    public Devis updateDevis(UpdateDevisCommand command) {
        Devis existing = devisRepository.findById(command.id())
                .orElseThrow(() -> new DevisNotFoundException(command.id()));

        if (existing.getStatut() != DevisStatus.BROUILLON) {
            throw new DevisWorkflowException(existing.getStatut().name(), "UPDATE");
        }

        BigDecimal newHt  = command.montantHt()  != null ? command.montantHt()  : existing.getMontantHt();
        BigDecimal newTva = command.tauxTva()     != null ? command.tauxTva()    : existing.getTauxTva();

        Devis updated = existing.toBuilder()
                .clientName(command.clientName()   != null ? command.clientName()   : existing.getClientName())
                .description(command.description() != null ? command.description()  : existing.getDescription())
                .montantHt(newHt)
                .tauxTva(newTva)
                .montantTtc(computeTtc(newHt, newTva))
                .updatedAt(Instant.now())
                .build();

        return devisRepository.save(updated);
    }

    @Override
    public Devis updateStatut(Long id, String newStatut) {
        Devis existing = devisRepository.findById(id)
                .orElseThrow(() -> new DevisNotFoundException(id));

        DevisStatus target;
        try {
            target = DevisStatus.valueOf(newStatut.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DevisWorkflowException(existing.getStatut().name(), newStatut);
        }

        if (!existing.canTransitionTo(target)) {
            throw new DevisWorkflowException(existing.getStatut().name(), target.name());
        }

        Devis updated = existing.toBuilder()
                .statut(target)
                .updatedAt(Instant.now())
                .build();

        Devis saved = devisRepository.save(updated);

        try {
            auditLogRepository.save(AuditEntry.builder()
                    .userId(new UserId(existing.getCreatedByUserId()))
                    .action("DEVIS_STATUT_CHANGED")
                    .entityType("Devis")
                    .entityId(String.valueOf(id))
                    .success(true)
                    .createdAt(Instant.now())
                    .build());
        } catch (Exception ignored) {
        }

        return saved;
    }

    @Override
    public void deleteDevis(Long id) {
        Devis existing = devisRepository.findById(id)
                .orElseThrow(() -> new DevisNotFoundException(id));

        if (existing.getStatut() != DevisStatus.BROUILLON) {
            throw new DevisWorkflowException(existing.getStatut().name(), "DELETE");
        }

        devisRepository.deleteById(id);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public PageResult<Devis> listDevis(DevisFilter filter, PageRequest pageRequest) {
        return devisRepository.findAll(filter, pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public Devis getDevisById(Long id) {
        return devisRepository.findById(id)
                .orElseThrow(() -> new DevisNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportToPdf(Long devisId, String projectName, String projectLocation) {
        Devis devis = getDevisById(devisId);
        return pdfExportPort.generateDevisPdf(new PdfExportPort.DevisPdfData(devis, projectName, projectLocation));
    }

    // ===== Helpers =====

    private BigDecimal computeTtc(BigDecimal ht, BigDecimal tauxTva) {
        if (ht == null) return BigDecimal.ZERO;
        BigDecimal tva = tauxTva != null ? tauxTva : BigDecimal.valueOf(20);
        return ht.multiply(BigDecimal.ONE.add(tva.divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
