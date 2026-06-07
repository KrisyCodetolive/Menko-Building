package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Devis;
import com.menko.building.domain.port.in.DevisQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface DevisRepositoryPort {

    Optional<Devis> findById(Long id);

    PageResult<Devis> findAll(DevisQueryUseCase.DevisFilter filter, PageRequest pageRequest);

    Devis save(Devis devis);

    void deleteById(Long id);

    boolean existsById(Long id);

    String generateNextDevisNumber();
}
