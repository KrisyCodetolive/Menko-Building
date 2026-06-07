package com.menko.building.domain.valueobject;

public enum IntervenantRole {
    CHEF_CHANTIER,
    RESPONSABLE_LOGISTIQUE,
    CONTROLEUR_TECHNIQUE,
    INTERLOCUTEUR_CLIENT,
    AUTRE;

    public static IntervenantRole fromString(String value) {
        try {
            return IntervenantRole.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Rôle intervenant invalide : " + value
                    + ". Valeurs acceptées : CHEF_CHANTIER, RESPONSABLE_LOGISTIQUE, CONTROLEUR_TECHNIQUE, INTERLOCUTEUR_CLIENT, AUTRE");
        }
    }
}
