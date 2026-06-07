package com.menko.building.domain.exception;

public class FournisseurNotFoundException extends DomainException {

    public FournisseurNotFoundException(Long id) {
        super("SUPPLIER_NOT_FOUND", "Fournisseur introuvable : " + id);
    }
}
