package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.List;
import java.util.Optional;

public interface WebhookRepositoryPort {

    Webhook             save(Webhook webhook);
    Optional<Webhook>   findById(Long id);
    PageResult<Webhook> findAll(PageRequest pageRequest);
    void                deleteById(Long id);
    List<Webhook>       findAllActive();
    List<Webhook>       findAllActiveByEvent(String eventType);

    WebhookDelivery             saveDelivery(WebhookDelivery delivery);
    PageResult<WebhookDelivery> findDeliveries(Long webhookId, PageRequest pageRequest);
}
