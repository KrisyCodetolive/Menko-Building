package com.menko.building.domain.port.out;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.StatutLivraison;

import java.util.List;
import java.util.Optional;

public interface BonLivraisonRepositoryPort {

    Optional<BonLivraison> findById(Long id);

    PageResult<BonLivraison> findByProject(Long projectId, StatutLivraison statut, PageRequest pageRequest);

    List<LigneBonLivraison> findLignesByBonId(Long bonLivraisonId);

    BonLivraison save(BonLivraison bonLivraison);

    LigneBonLivraison saveLigne(LigneBonLivraison ligne);

    void deleteById(Long id);

    void deleteLigneById(Long ligneId);

    String generateNumero();
}
