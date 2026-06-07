package com.menko.building.domain.port.out;

import com.menko.building.domain.model.ControleMateriau;

import java.util.List;
import java.util.Optional;

public interface ControleMateriauRepositoryPort {

    Optional<ControleMateriau> findById(Long id);

    List<ControleMateriau> findByProjectId(Long projectId);

    ControleMateriau save(ControleMateriau controle);
}
