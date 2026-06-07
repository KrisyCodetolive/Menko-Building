package com.menko.building.domain.exception;

public class BonLivraisonNotFoundException extends DomainException {

    public BonLivraisonNotFoundException(Long id) {
        super("DELIVERY_NOT_FOUND", "Bon de livraison introuvable : " + id);
    }
}
