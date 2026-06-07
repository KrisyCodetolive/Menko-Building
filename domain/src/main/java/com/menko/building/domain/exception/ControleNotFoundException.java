package com.menko.building.domain.exception;

public class ControleNotFoundException extends DomainException {

    public ControleNotFoundException(Long id) {
        super("CONTROLE_NOT_FOUND", "Contrôle de matériau introuvable : ID " + id);
    }
}
