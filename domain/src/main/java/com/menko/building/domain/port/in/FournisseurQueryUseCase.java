package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface FournisseurQueryUseCase {

    PageResult<Fournisseur> listFournisseurs(String search, Boolean activeOnly, PageRequest pageRequest);

    Fournisseur getFournisseur(Long fournisseurId);
}
