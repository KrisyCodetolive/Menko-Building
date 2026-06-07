package com.menko.building.domain.exception;

public class DQENotFoundException extends DomainException {

    public DQENotFoundException(Long projectId) {
        super("DQE_NOT_FOUND", "Aucune DQE trouvée pour le projet ID : " + projectId);
    }

    public DQENotFoundException(String context, Long id) {
        super("DQE_NOT_FOUND", "DQE introuvable : " + context + " ID : " + id);
    }
}
