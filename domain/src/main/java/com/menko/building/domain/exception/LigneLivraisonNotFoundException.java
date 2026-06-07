package com.menko.building.domain.exception;

public class LigneLivraisonNotFoundException extends DomainException {

    public LigneLivraisonNotFoundException(Long id) {
        super("DELIVERY_LINE_NOT_FOUND", "Ligne de livraison introuvable : " + id);
    }
}
