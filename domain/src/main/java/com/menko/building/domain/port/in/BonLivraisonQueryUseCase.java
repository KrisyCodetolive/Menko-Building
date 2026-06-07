package com.menko.building.domain.port.in;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.StatutLivraison;

import java.util.List;

public interface BonLivraisonQueryUseCase {

    PageResult<BonLivraison> listByProject(Long projectId, StatutLivraison statut, PageRequest pageRequest);

    BonLivraison getBonLivraison(Long bonLivraisonId);

    List<LigneBonLivraison> getLignes(Long bonLivraisonId);
}
