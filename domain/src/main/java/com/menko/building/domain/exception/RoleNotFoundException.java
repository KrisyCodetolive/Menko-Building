package com.menko.building.domain.exception;

public class RoleNotFoundException extends DomainException {

    public RoleNotFoundException(String roleName) {
        super("ROLE_NOT_FOUND", "Rôle introuvable : " + roleName);
    }
}
