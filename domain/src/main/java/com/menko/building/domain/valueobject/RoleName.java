package com.menko.building.domain.valueobject;

public enum RoleName {
    ADMIN,
    RESPONSABLE_PROJET,
    CHEF_CHANTIER,
    RESPONSABLE_LOGISTIQUE,
    DIRECTION;

    public static RoleName fromString(String value) {
        try {
            return RoleName.valueOf(value.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rôle inconnu : " + value);
        }
    }
}
