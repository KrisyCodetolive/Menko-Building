package com.menko.building.domain.exception;

public class InvalidDownloadTokenException extends DomainException {

    public InvalidDownloadTokenException() {
        super("INVALID_DOWNLOAD_TOKEN", "Token de téléchargement invalide, expiré ou déjà utilisé");
    }
}
