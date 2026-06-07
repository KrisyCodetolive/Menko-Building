package com.menko.building.domain.exception;

public class NotificationNotFoundException extends DomainException {

    public NotificationNotFoundException(Long id) {
        super("NOTIFICATION_NOT_FOUND", "Notification introuvable : ID " + id);
    }
}
