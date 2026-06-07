package com.menko.building.domain.exception;

public class WebhookNotFoundException extends DomainException {

    public WebhookNotFoundException(Long id) {
        super("WEBHOOK_NOT_FOUND", "Webhook introuvable : ID " + id);
    }
}
