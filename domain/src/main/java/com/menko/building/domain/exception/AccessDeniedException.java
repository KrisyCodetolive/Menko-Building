package com.menko.building.domain.exception;

public class AccessDeniedException extends DomainException {

    public AccessDeniedException() {
        super("ACCESS_DENIED", "Accès refusé : permissions insuffisantes");
    }

    public AccessDeniedException(String resource) {
        super("ACCESS_DENIED", "Accès refusé pour la ressource : " + resource);
    }
}
