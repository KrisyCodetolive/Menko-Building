package com.menko.building.domain.exception;

public class InvalidPasswordException extends DomainException {

    public InvalidPasswordException(String reason) {
        super("INVALID_PASSWORD", reason);
    }
}
