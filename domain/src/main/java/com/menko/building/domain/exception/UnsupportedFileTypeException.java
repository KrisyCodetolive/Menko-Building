package com.menko.building.domain.exception;

public class UnsupportedFileTypeException extends DomainException {

    public UnsupportedFileTypeException(String mimeType) {
        super("UNSUPPORTED_FILE_TYPE", "Type de fichier non autorisé : " + mimeType);
    }
}
