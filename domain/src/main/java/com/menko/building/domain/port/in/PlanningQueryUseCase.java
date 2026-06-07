package com.menko.building.domain.port.in;

import com.menko.building.domain.model.PlanningPhase;

import java.util.List;

public interface PlanningQueryUseCase {

    List<PlanningPhase> getProjectPlanning(Long projectId);

    PlanningPhase getPhaseById(Long phaseId);
}
