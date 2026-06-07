package com.menko.building.domain.valueobject;

public enum DocumentStatus {
    ACTIF,
    ARCHIVE;

    public static DocumentStatus fromString(String value) {
        try {
            return valueOf(value.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Statut de document invalide : " + value);
        }
    }
}
