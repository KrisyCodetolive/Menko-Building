package com.menko.building.domain.exception;

public class InvalidCredentialsException extends DomainException {

    public InvalidCredentialsException() {
        super("INVALID_CREDENTIALS", "Email ou mot de passe incorrect");
    }
}
