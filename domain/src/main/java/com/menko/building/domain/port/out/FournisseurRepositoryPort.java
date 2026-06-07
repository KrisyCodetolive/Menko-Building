package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface FournisseurRepositoryPort {

    Optional<Fournisseur> findById(Long id);

    Optional<Fournisseur> findBySiret(String siret);

    PageResult<Fournisseur> findAll(String search, Boolean activeOnly, PageRequest pageRequest);

    Fournisseur save(Fournisseur fournisseur);

    void deleteById(Long id);
}
