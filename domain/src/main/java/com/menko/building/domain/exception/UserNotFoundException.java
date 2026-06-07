package com.menko.building.domain.exception;

public class UserNotFoundException extends DomainException {

    public UserNotFoundException(Long id) {
        super("USER_NOT_FOUND", "Utilisateur introuvable avec l'ID : " + id);
    }

    public UserNotFoundException(String email) {
        super("USER_NOT_FOUND", "Utilisateur introuvable avec l'email : " + email);
    }
}
