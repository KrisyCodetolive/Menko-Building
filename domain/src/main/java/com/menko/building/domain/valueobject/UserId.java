package com.menko.building.domain.valueobject;

public record UserId(Long value) {

    public UserId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("UserId doit être un nombre positif");
        }
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
