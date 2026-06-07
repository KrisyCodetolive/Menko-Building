package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.port.in.FactureQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface FactureRepositoryPort {

    Optional<Facture> findById(Long id);

    PageResult<Facture> findAll(FactureQueryUseCase.FactureFilter filter, PageRequest pageRequest);

    Facture save(Facture facture);

    boolean existsByDevisId(Long devisId);

    String generateNextFactureNumber();
}
