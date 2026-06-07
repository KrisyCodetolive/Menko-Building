package com.menko.building.application.usecase;

import com.menko.building.domain.annotation.AuditLog;
import com.menko.building.domain.exception.BonLivraisonNotFoundException;
import com.menko.building.domain.exception.BonLivraisonWorkflowException;
import com.menko.building.domain.exception.LigneLivraisonNotFoundException;
import com.menko.building.domain.exception.MateriauNotFoundException;
import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.port.in.BonLivraisonCommandUseCase;
import com.menko.building.domain.port.in.BonLivraisonQueryUseCase;
import com.menko.building.domain.port.out.BonLivraisonRepositoryPort;
import com.menko.building.domain.port.out.MateriauRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.StatutLivraison;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BonLivraisonUseCaseImpl implements BonLivraisonCommandUseCase, BonLivraisonQueryUseCase {

    private final BonLivraisonRepositoryPort bonRepository;
    private final MateriauRepositoryPort     materiauRepository;

    // ===== COMMAND =====

    @Override
    @AuditLog(action = "BON_LIVRAISON_CREATED", entityType = "BonLivraison")
    public BonLivraison createBonLivraison(CreateBonLivraisonCommand command) {
        String numero = bonRepository.generateNumero();
        BonLivraison bon = BonLivraison.builder()
                .projectId(command.projectId())
                .fournisseurId(command.fournisseurId())
                .numero(numero)
                .dateLivraisonPrevue(command.dateLivraisonPrevue())
                .statut(StatutLivraison.PLANIFIEE)
                .notes(command.notes())
                .createdBy(command.createdBy())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return bonRepository.save(bon);
    }

    @Override
    @AuditLog(action = "BON_LIVRAISON_UPDATED", entityType = "BonLivraison")
    public BonLivraison updateBonLivraison(UpdateBonLivraisonCommand command) {
        BonLivraison existing = bonRepository.findById(command.bonLivraisonId())
                .orElseThrow(() -> new BonLivraisonNotFoundException(command.bonLivraisonId()));
        if (!existing.isModifiable()) {
            throw new BonLivraisonWorkflowException(
                    "Impossible de modifier un bon de livraison avec statut " + existing.getStatut());
        }
        BonLivraison updated = existing.toBuilder()
                .fournisseurId(command.fournisseurId())
                .dateLivraisonPrevue(command.dateLivraisonPrevue())
                .notes(command.notes())
                .updatedAt(Instant.now())
                .build();
        return bonRepository.save(updated);
    }

    @Override
    @AuditLog(action = "BON_LIVRAISON_STATUT_CHANGED", entityType = "BonLivraison")
    public BonLivraison changeStatut(ChangeStatutCommand command) {
        BonLivraison existing = bonRepository.findById(command.bonLivraisonId())
                .orElseThrow(() -> new BonLivraisonNotFoundException(command.bonLivraisonId()));

        if (!existing.canTransitionTo(command.statut())) {
            throw new BonLivraisonWorkflowException(
                    "Transition invalide : " + existing.getStatut() + " → " + command.statut());
        }

        BonLivraison updated = existing.toBuilder()
                .statut(command.statut())
                .dateLivraisonReelle(command.dateLivraisonReelle())
                .updatedAt(Instant.now())
                .build();
        BonLivraison saved = bonRepository.save(updated);

        // Mise à jour automatique du stock matériaux lors d'une réception
        if (command.statut() == StatutLivraison.LIVREE || command.statut() == StatutLivraison.PARTIELLE) {
            List<LigneBonLivraison> lignes = bonRepository.findLignesByBonId(existing.getId());
            for (LigneBonLivraison ligne : lignes) {
                if (ligne.getMateriauId() != null && ligne.getQuantiteRecue() != null
                        && ligne.getQuantiteRecue().signum() > 0) {
                    materiauRepository.findById(ligne.getMateriauId()).ifPresent(mat -> {
                        Materiau updated2 = mat.toBuilder()
                                .quantiteRestante(mat.getQuantiteRestante().add(ligne.getQuantiteRecue()))
                                .build();
                        materiauRepository.save(updated2);
                    });
                }
            }
        }

        return saved;
    }

    @Override
    @AuditLog(action = "BON_LIVRAISON_DELETED", entityType = "BonLivraison", entityIdArgIndex = 0)
    public void deleteBonLivraison(Long bonLivraisonId) {
        BonLivraison existing = bonRepository.findById(bonLivraisonId)
                .orElseThrow(() -> new BonLivraisonNotFoundException(bonLivraisonId));
        if (!existing.isModifiable()) {
            throw new BonLivraisonWorkflowException(
                    "Impossible de supprimer un bon avec statut " + existing.getStatut());
        }
        bonRepository.deleteById(bonLivraisonId);
    }

    @Override
    public LigneBonLivraison addLigne(AddLigneCommand command) {
        BonLivraison bon = bonRepository.findById(command.bonLivraisonId())
                .orElseThrow(() -> new BonLivraisonNotFoundException(command.bonLivraisonId()));
        if (!bon.isModifiable()) {
            throw new BonLivraisonWorkflowException(
                    "Impossible d'ajouter une ligne à un bon avec statut " + bon.getStatut());
        }
        LigneBonLivraison ligne = LigneBonLivraison.builder()
                .bonLivraisonId(command.bonLivraisonId())
                .materiauId(command.materiauId())
                .referenceMateriau(command.referenceMateriau())
                .description(command.description())
                .quantite(command.quantite())
                .unite(command.unite())
                .quantiteRecue(command.quantiteRecue() != null ? command.quantiteRecue() : java.math.BigDecimal.ZERO)
                .createdAt(Instant.now())
                .build();
        return bonRepository.saveLigne(ligne);
    }

    @Override
    public void deleteLigne(Long bonLivraisonId, Long ligneId) {
        BonLivraison bon = bonRepository.findById(bonLivraisonId)
                .orElseThrow(() -> new BonLivraisonNotFoundException(bonLivraisonId));
        if (!bon.isModifiable()) {
            throw new BonLivraisonWorkflowException(
                    "Impossible de supprimer une ligne d'un bon avec statut " + bon.getStatut());
        }
        List<LigneBonLivraison> lignes = bonRepository.findLignesByBonId(bonLivraisonId);
        boolean exists = lignes.stream().anyMatch(l -> l.getId().equals(ligneId));
        if (!exists) {
            throw new LigneLivraisonNotFoundException(ligneId);
        }
        bonRepository.deleteLigneById(ligneId);
    }

    // ===== QUERY =====

    @Override
    @Transactional(readOnly = true)
    public PageResult<BonLivraison> listByProject(Long projectId, StatutLivraison statut, PageRequest pageRequest) {
        return bonRepository.findByProject(projectId, statut, pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public BonLivraison getBonLivraison(Long bonLivraisonId) {
        return bonRepository.findById(bonLivraisonId)
                .orElseThrow(() -> new BonLivraisonNotFoundException(bonLivraisonId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LigneBonLivraison> getLignes(Long bonLivraisonId) {
        if (bonRepository.findById(bonLivraisonId).isEmpty()) {
            throw new BonLivraisonNotFoundException(bonLivraisonId);
        }
        return bonRepository.findLignesByBonId(bonLivraisonId);
    }
}
