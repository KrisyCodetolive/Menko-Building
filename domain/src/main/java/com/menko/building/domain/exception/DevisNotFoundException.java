package com.menko.building.domain.exception;

public class DevisNotFoundException extends DomainException {

    public DevisNotFoundException(Long id) {
        super("DEVIS_NOT_FOUND", "Devis introuvable avec l'ID : " + id);
    }
}
