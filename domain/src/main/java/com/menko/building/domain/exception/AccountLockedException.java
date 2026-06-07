package com.menko.building.domain.exception;

import java.time.Instant;

public class AccountLockedException extends DomainException {

    private final Instant lockedUntil;

    public AccountLockedException(Instant lockedUntil) {
        super("ACCOUNT_LOCKED", "Compte temporairement verrouillé suite à trop de tentatives échouées");
        this.lockedUntil = lockedUntil;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }
}
