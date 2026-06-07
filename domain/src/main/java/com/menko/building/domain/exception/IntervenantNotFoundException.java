package com.menko.building.domain.exception;

public class IntervenantNotFoundException extends DomainException {

    public IntervenantNotFoundException(Long id) {
        super("INTERVENANT_NOT_FOUND", "Intervenant introuvable avec l'ID : " + id);
    }
}
