package com.menko.building.domain.exception;

public class TokenExpiredException extends DomainException {

    public TokenExpiredException() {
        super("TOKEN_EXPIRED", "Le token a expiré");
    }

    public TokenExpiredException(String tokenType) {
        super("TOKEN_EXPIRED", "Le token " + tokenType + " a expiré");
    }
}
