package com.menko.building.domain.exception;

public class PlanningPhaseNotFoundException extends DomainException {

    public PlanningPhaseNotFoundException(Long id) {
        super("PLANNING_NOT_FOUND", "Phase de planning introuvable : ID " + id);
    }
}
