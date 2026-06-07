package com.menko.building.domain.exception;

public class AccountDisabledException extends DomainException {

    public AccountDisabledException() {
        super("ACCOUNT_DISABLED", "Ce compte a été désactivé");
    }
}
