package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DQENotFoundException;
import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.port.in.DQECommandUseCase;
import com.menko.building.domain.port.in.DQEQueryUseCase;
import com.menko.building.domain.port.out.DQEVersionRepositoryPort;
import com.menko.building.domain.port.out.ExcelExportPort;
import com.menko.building.domain.port.out.ExcelImportPort;
import com.menko.building.domain.port.out.LigneDQERepositoryPort;
import com.menko.building.domain.valueobject.Unite;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DQEUseCaseImpl implements DQECommandUseCase, DQEQueryUseCase {

    private final DQEVersionRepositoryPort dqeVersionRepository;
    private final LigneDQERepositoryPort   ligneRepository;
    private final ExcelExportPort          excelExportPort;
    private final ExcelImportPort          excelImportPort;

    // ===== COMMAND =====

    @Override
    public DQEVersion createOrRevise(CreateDQECommand command) {
        int nextVersion = dqeVersionRepository.getNextVersionNumber(command.projectId());
        dqeVersionRepository.deactivatePreviousVersions(command.projectId());

        DQEVersion version = DQEVersion.builder()
                .projectId(command.projectId())
                .versionNumber(nextVersion)
                .budgetTotal(BigDecimal.ZERO)
                .notes(command.notes())
                .isCurrent(true)
                .createdByUserId(command.createdByUserId())
                .createdAt(Instant.now())
                .lignes(List.of())
                .build();

        return dqeVersionRepository.save(version);
    }

    @Override
    public LigneDQE addLigne(AddLigneCommand command) {
        DQEVersion version = dqeVersionRepository.findById(command.dqeVersionId())
                .orElseThrow(() -> new DQENotFoundException("version", command.dqeVersionId()));

        Unite unite = parseUnite(command.unite());
        BigDecimal coutTotal = command.quantiteEstimee()
                .multiply(command.prixUnitaire())
                .setScale(2, RoundingMode.HALF_UP);

        LigneDQE ligne = LigneDQE.builder()
                .dqeVersionId(command.dqeVersionId())
                .projectId(version.getProjectId())
                .reference(command.reference())
                .description(command.description())
                .quantiteEstimee(command.quantiteEstimee())
                .unite(unite)
                .prixUnitaire(command.prixUnitaire())
                .coutTotal(coutTotal)
                .ordre(command.ordre())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        LigneDQE saved = ligneRepository.save(ligne);
        recalculateBudget(command.dqeVersionId());
        return saved;
    }

    @Override
    public LigneDQE updateLigne(UpdateLigneCommand command) {
        LigneDQE existing = ligneRepository.findById(command.ligneId())
                .orElseThrow(() -> new DQENotFoundException("ligne", command.ligneId()));

        Unite unite = command.unite() != null ? parseUnite(command.unite()) : existing.getUnite();
        BigDecimal newHt  = command.quantiteEstimee() != null ? command.quantiteEstimee() : existing.getQuantiteEstimee();
        BigDecimal newPu  = command.prixUnitaire()    != null ? command.prixUnitaire()    : existing.getPrixUnitaire();
        BigDecimal coutTotal = newHt.multiply(newPu).setScale(2, RoundingMode.HALF_UP);

        LigneDQE updated = existing.toBuilder()
                .reference(command.reference()    != null ? command.reference()    : existing.getReference())
                .description(command.description() != null ? command.description() : existing.getDescription())
                .quantiteEstimee(newHt)
                .unite(unite)
                .prixUnitaire(newPu)
                .coutTotal(coutTotal)
                .ordre(command.ordre() > 0 ? command.ordre() : existing.getOrdre())
                .updatedAt(Instant.now())
                .build();

        LigneDQE saved = ligneRepository.save(updated);
        recalculateBudget(existing.getDqeVersionId());
        return saved;
    }

    @Override
    public void deleteLigne(Long ligneId) {
        LigneDQE existing = ligneRepository.findById(ligneId)
                .orElseThrow(() -> new DQENotFoundException("ligne", ligneId));
        Long versionId = existing.getDqeVersionId();
        ligneRepository.deleteById(ligneId);
        recalculateBudget(versionId);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public DQEVersion getCurrentDQE(Long projectId) {
        return dqeVersionRepository.findCurrentByProjectId(projectId)
                .orElseThrow(() -> new DQENotFoundException(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public DQEVersion getDQEVersionById(Long versionId) {
        return dqeVersionRepository.findById(versionId)
                .orElseThrow(() -> new DQENotFoundException("version", versionId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DQEVersion> getDQEHistory(Long projectId) {
        return dqeVersionRepository.findAllByProjectId(projectId);
    }

    @Override
    public DQEVersion importFromExcel(ImportDQEFromExcelCommand command) {
        List<ExcelImportPort.ImportedLigne> lignes = excelImportPort.importDqeFromExcel(command.excelData());

        DQEVersion version = createOrRevise(new CreateDQECommand(command.projectId(), "Import Excel", command.createdByUserId()));

        for (ExcelImportPort.ImportedLigne l : lignes) {
            addLigne(new AddLigneCommand(
                    version.getId(),
                    l.reference(),
                    l.description(),
                    l.quantiteEstimee(),
                    l.unite(),
                    l.prixUnitaire(),
                    l.ordre()
            ));
        }

        return getDQEVersionById(version.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] exportToExcel(Long dqeVersionId, String projectName) {
        DQEVersion version = dqeVersionRepository.findById(dqeVersionId)
                .orElseThrow(() -> new DQENotFoundException("version", dqeVersionId));
        return excelExportPort.exportDqeToExcel(version, projectName);
    }

    // ===== Helpers =====

    private void recalculateBudget(Long dqeVersionId) {
        DQEVersion version = dqeVersionRepository.findById(dqeVersionId)
                .orElseThrow(() -> new DQENotFoundException("version", dqeVersionId));

        BigDecimal budgetTotal = version.getLignes().stream()
                .map(LigneDQE::getCoutTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        dqeVersionRepository.save(version.toBuilder()
                .budgetTotal(budgetTotal)
                .build());

    }

    private Unite parseUnite(String unite) {
        try {
            return Unite.valueOf(unite.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unité invalide : " + unite);
        }
    }
}
