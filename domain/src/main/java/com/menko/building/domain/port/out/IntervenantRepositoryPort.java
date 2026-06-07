package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Intervenant;

import java.util.List;
import java.util.Optional;

public interface IntervenantRepositoryPort {

    List<Intervenant> findByProjectId(Long projectId);

    Optional<Intervenant> findById(Long id);

    Intervenant save(Intervenant intervenant);

    void deleteById(Long id);
}
