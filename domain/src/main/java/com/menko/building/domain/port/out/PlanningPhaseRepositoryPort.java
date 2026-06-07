package com.menko.building.domain.port.out;

import com.menko.building.domain.model.PlanningPhase;

import java.util.List;
import java.util.Optional;

public interface PlanningPhaseRepositoryPort {

    Optional<PlanningPhase> findById(Long id);

    List<PlanningPhase> findByProjectId(Long projectId);

    PlanningPhase save(PlanningPhase phase);

    void deleteById(Long id);
}
