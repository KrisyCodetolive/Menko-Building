package com.menko.building.application.usecase;

import com.menko.building.domain.annotation.AuditLog;
import com.menko.building.domain.exception.MateriauNotFoundException;
import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.domain.port.in.MateriauCommandUseCase;
import com.menko.building.domain.port.in.MateriauQueryUseCase;
import com.menko.building.domain.port.out.MateriauRepositoryPort;
import com.menko.building.domain.port.out.MateriauUtilisationRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MateriauUseCaseImpl implements MateriauCommandUseCase, MateriauQueryUseCase {

    private final MateriauRepositoryPort            materiauRepository;
    private final MateriauUtilisationRepositoryPort utilisationRepository;

    // ===== COMMAND =====

    @Override
    @AuditLog(action = "MATERIAU_CREATED", entityType = "Materiau")
    public Materiau createMateriau(CreateMateriauCommand command) {
        Materiau materiau = Materiau.builder()
                .projectId(command.projectId())
                .reference(command.reference())
                .description(command.description())
                .quantiteDeclaree(command.quantiteDeclaree())
                .quantiteRestante(command.quantiteDeclaree())
                .unite(command.unite())
                .seuilAlerte(command.seuilAlerte())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return materiauRepository.save(materiau);
    }

    @Override
    @AuditLog(action = "MATERIAU_UPDATED", entityType = "Materiau")
    public Materiau updateMateriau(UpdateMateriauCommand command) {
        Materiau existing = materiauRepository.findById(command.materiauId())
                .orElseThrow(() -> new MateriauNotFoundException(command.materiauId()));

        // Recalculate restante if declared quantity changed
        java.math.BigDecimal newDeclaree = command.quantiteDeclaree() != null
                ? command.quantiteDeclaree() : existing.getQuantiteDeclaree();
        java.math.BigDecimal totalUtilisee = utilisationRepository.sumQuantiteByMateriauId(command.materiauId());
        java.math.BigDecimal newRestante = newDeclaree.subtract(totalUtilisee);

        Materiau updated = existing.toBuilder()
                .reference(command.reference() != null ? command.reference() : existing.getReference())
                .description(command.description() != null ? command.description() : existing.getDescription())
                .quantiteDeclaree(newDeclaree)
                .quantiteRestante(newRestante)
                .unite(command.unite() != null ? command.unite() : existing.getUnite())
                .seuilAlerte(command.seuilAlerte())
                .updatedAt(Instant.now())
                .build();

        return materiauRepository.save(updated);
    }

    @Override
    @AuditLog(action = "MATERIAU_DELETED", entityType = "Materiau", entityIdArgIndex = 0)
    public void deleteMateriau(Long materiauId) {
        if (materiauRepository.findById(materiauId).isEmpty()) {
            throw new MateriauNotFoundException(materiauId);
        }
        materiauRepository.deleteById(materiauId);
    }

    @Override
    @AuditLog(action = "MATERIAU_UTILISATION_ADDED", entityType = "Materiau")
    public MateriauUtilisation addUtilisation(AddUtilisationCommand command) {
        Materiau materiau = materiauRepository.findById(command.materiauId())
                .orElseThrow(() -> new MateriauNotFoundException(command.materiauId()));

        MateriauUtilisation utilisation = MateriauUtilisation.builder()
                .materiauId(command.materiauId())
                .quantite(command.quantite())
                .dateUtilisation(command.dateUtilisation())
                .notes(command.notes())
                .enregistrePar(command.enregistrePar())
                .build();
        MateriauUtilisation saved = utilisationRepository.save(utilisation);

        // Update quantiteRestante on parent
        Materiau refreshed = materiau.withUtilisation(command.quantite());
        materiauRepository.save(refreshed);

        return saved;
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public List<Materiau> getProjectMateriaux(Long projectId) {
        return materiauRepository.findByProjectId(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public Materiau getMateriauById(Long materiauId) {
        return materiauRepository.findById(materiauId)
                .orElseThrow(() -> new MateriauNotFoundException(materiauId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MateriauUtilisation> getUtilisations(Long materiauId) {
        if (materiauRepository.findById(materiauId).isEmpty()) {
            throw new MateriauNotFoundException(materiauId);
        }
        return utilisationRepository.findByMateriauId(materiauId);
    }
}
