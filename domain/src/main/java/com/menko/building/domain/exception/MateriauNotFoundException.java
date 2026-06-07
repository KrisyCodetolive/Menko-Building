package com.menko.building.domain.exception;

public class MateriauNotFoundException extends DomainException {

    public MateriauNotFoundException(Long id) {
        super("MATERIAL_NOT_FOUND", "Matériau introuvable : ID " + id);
    }
}
