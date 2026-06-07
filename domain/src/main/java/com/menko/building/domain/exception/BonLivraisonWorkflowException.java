package com.menko.building.domain.exception;

public class BonLivraisonWorkflowException extends DomainException {

    public BonLivraisonWorkflowException(String message) {
        super("DELIVERY_WORKFLOW_ERROR", message);
    }
}
