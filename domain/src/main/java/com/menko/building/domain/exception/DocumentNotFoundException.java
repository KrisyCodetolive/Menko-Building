package com.menko.building.domain.exception;

public class DocumentNotFoundException extends DomainException {

    public DocumentNotFoundException(Long id) {
        super("DOCUMENT_NOT_FOUND", "Document introuvable avec l'identifiant : " + id);
    }
}
