package com.menko.building.domain.exception;

public class InvalidTokenException extends DomainException {

    public InvalidTokenException() {
        super("INVALID_TOKEN", "Token invalide ou révoqué");
    }

    public InvalidTokenException(String message) {
        super("INVALID_TOKEN", message);
    }
}
