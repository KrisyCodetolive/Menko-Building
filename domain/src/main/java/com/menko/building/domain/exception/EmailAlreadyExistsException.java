package com.menko.building.domain.exception;

public class EmailAlreadyExistsException extends DomainException {

    public EmailAlreadyExistsException(String email) {
        super("EMAIL_ALREADY_EXISTS", "Un compte existe déjà avec l'adresse : " + email);
    }
}
