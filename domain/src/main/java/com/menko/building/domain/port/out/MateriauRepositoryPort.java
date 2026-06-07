package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Materiau;

import java.util.List;
import java.util.Optional;

public interface MateriauRepositoryPort {

    Optional<Materiau> findById(Long id);

    List<Materiau> findByProjectId(Long projectId);

    Materiau save(Materiau materiau);

    void deleteById(Long id);
}
