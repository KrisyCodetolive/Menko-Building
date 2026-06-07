package com.menko.building.domain.valueobject;

public enum ProjectStatus {
    ETUDE, EN_COURS, SUSPENDU, TERMINE, ANNULE;

    public static ProjectStatus fromString(String value) {
        try {
            return ProjectStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Statut de projet invalide : " + value + ". Valeurs acceptées : ETUDE, EN_COURS, SUSPENDU, TERMINE, ANNULE");
        }
    }
}
