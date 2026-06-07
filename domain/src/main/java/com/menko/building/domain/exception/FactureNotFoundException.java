package com.menko.building.domain.exception;

public class FactureNotFoundException extends DomainException {

    public FactureNotFoundException(Long id) {
        super("FACTURE_NOT_FOUND", "Facture introuvable avec l'ID : " + id);
    }
}
