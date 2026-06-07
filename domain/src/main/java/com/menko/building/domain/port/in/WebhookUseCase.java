package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.List;

public interface WebhookUseCase {

    record CreateWebhookCommand(
            String       name,
            String       url,
            List<String> events,
            String       secret,
            Long         createdBy
    ) {}

    record UpdateWebhookCommand(
            Long         id,
            String       name,
            String       url,
            List<String> events,
            String       secret,
            Boolean      active
    ) {}

    Webhook                     createWebhook(CreateWebhookCommand cmd);
    Webhook                     updateWebhook(UpdateWebhookCommand cmd);
    void                        deleteWebhook(Long id);
    Webhook                     getWebhook(Long id);
    PageResult<Webhook>         listWebhooks(PageRequest pageRequest);
    void                        toggleWebhook(Long id, boolean active);
    PageResult<WebhookDelivery> getDeliveries(Long webhookId, PageRequest pageRequest);
}
