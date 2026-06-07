package com.menko.building.domain.port.in;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.valueobject.StatutLivraison;
import com.menko.building.domain.valueobject.Unite;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface BonLivraisonCommandUseCase {

    record CreateBonLivraisonCommand(
            Long      projectId,
            Long      fournisseurId,
            LocalDate dateLivraisonPrevue,
            String    notes,
            Long      createdBy
    ) {}

    record UpdateBonLivraisonCommand(
            Long      bonLivraisonId,
            Long      fournisseurId,
            LocalDate dateLivraisonPrevue,
            String    notes
    ) {}

    record ChangeStatutCommand(
            Long            bonLivraisonId,
            StatutLivraison statut,
            LocalDate       dateLivraisonReelle
    ) {}

    record AddLigneCommand(
            Long       bonLivraisonId,
            Long       materiauId,
            String     referenceMateriau,
            String     description,
            BigDecimal quantite,
            Unite      unite,
            BigDecimal quantiteRecue
    ) {}

    BonLivraison createBonLivraison(CreateBonLivraisonCommand command);

    BonLivraison updateBonLivraison(UpdateBonLivraisonCommand command);

    BonLivraison changeStatut(ChangeStatutCommand command);

    void deleteBonLivraison(Long bonLivraisonId);

    LigneBonLivraison addLigne(AddLigneCommand command);

    void deleteLigne(Long bonLivraisonId, Long ligneId);
}
