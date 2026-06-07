package com.menko.building.domain.exception;

public class DevisWorkflowException extends DomainException {

    public DevisWorkflowException(String currentStatut, String targetStatut) {
        super("DEVIS_WORKFLOW_INVALID",
                "Transition invalide du statut '" + currentStatut + "' vers '" + targetStatut + "'");
    }
}
