package com.menko.building.domain.valueobject;

public record Email(String value) {

    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    public Email {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Email ne peut pas être vide");
        }
        value = value.toLowerCase().trim();
        if (!value.matches(EMAIL_REGEX)) {
            throw new IllegalArgumentException("Format d'email invalide : " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
