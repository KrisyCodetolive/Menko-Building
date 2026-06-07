package com.menko.building.domain.valueobject;

public enum DocumentType {
    PLAN_MISSION,
    CARTE_SITE,
    EXTRAIT_TOPO,
    COTATION,
    RELEVE_TECHNIQUE;

    public static DocumentType fromString(String value) {
        try {
            return valueOf(value.toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Type de document invalide : " + value);
        }
    }
}
