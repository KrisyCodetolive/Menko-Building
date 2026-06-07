package com.menko.building.domain.port.in;

import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.domain.valueobject.PhaseType;

import java.time.LocalDate;

public interface PlanningCommandUseCase {

    record CreatePhaseCommand(
            Long      projectId,
            String    nom,
            PhaseType type,
            LocalDate dateDebut,
            LocalDate dateFinPrevue,
            Long      responsableId,
            String    description,
            int       ordre
    ) {}

    record UpdatePhaseCommand(
            Long      phaseId,
            String    nom,
            PhaseType type,
            LocalDate dateDebut,
            LocalDate dateFinPrevue,
            LocalDate dateFinReelle,
            Long      responsableId,
            String    description,
            int       ordre
    ) {}

    record UpdateAvancementCommand(Long phaseId, int avancement) {}

    PlanningPhase createPhase(CreatePhaseCommand command);

    PlanningPhase updatePhase(UpdatePhaseCommand command);

    PlanningPhase updateAvancement(UpdateAvancementCommand command);

    void deletePhase(Long phaseId);
}
