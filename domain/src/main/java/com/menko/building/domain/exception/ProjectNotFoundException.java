package com.menko.building.domain.exception;

public class ProjectNotFoundException extends DomainException {

    public ProjectNotFoundException(Long id) {
        super("PROJECT_NOT_FOUND", "Projet introuvable avec l'ID : " + id);
    }
}
