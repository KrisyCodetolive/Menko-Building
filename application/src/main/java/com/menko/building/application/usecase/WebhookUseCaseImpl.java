package com.menko.building.application.usecase;

import com.menko.building.domain.exception.WebhookNotFoundException;
import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.port.in.WebhookUseCase;
import com.menko.building.domain.port.out.WebhookRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class WebhookUseCaseImpl implements WebhookUseCase {

    private final WebhookRepositoryPort webhookRepository;

    @Override
    public Webhook createWebhook(CreateWebhookCommand cmd) {
        Webhook webhook = Webhook.builder()
                .name(cmd.name())
                .url(cmd.url())
                .events(cmd.events())
                .secret(cmd.secret())
                .active(true)
                .createdBy(cmd.createdBy())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return webhookRepository.save(webhook);
    }

    @Override
    public Webhook updateWebhook(UpdateWebhookCommand cmd) {
        Webhook existing = webhookRepository.findById(cmd.id())
                .orElseThrow(() -> new WebhookNotFoundException(cmd.id()));

        Webhook updated = existing.toBuilder()
                .name(cmd.name()   != null ? cmd.name()   : existing.getName())
                .url(cmd.url()     != null ? cmd.url()     : existing.getUrl())
                .events(cmd.events() != null ? cmd.events() : existing.getEvents())
                .secret(cmd.secret() != null && !cmd.secret().isBlank()
                        ? cmd.secret() : existing.getSecret())
                .active(cmd.active() != null ? cmd.active() : existing.isActive())
                .updatedAt(Instant.now())
                .build();
        return webhookRepository.save(updated);
    }

    @Override
    public void deleteWebhook(Long id) {
        if (webhookRepository.findById(id).isEmpty()) {
            throw new WebhookNotFoundException(id);
        }
        webhookRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Webhook getWebhook(Long id) {
        return webhookRepository.findById(id)
                .orElseThrow(() -> new WebhookNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Webhook> listWebhooks(PageRequest pageRequest) {
        return webhookRepository.findAll(pageRequest);
    }

    @Override
    public void toggleWebhook(Long id, boolean active) {
        Webhook existing = webhookRepository.findById(id)
                .orElseThrow(() -> new WebhookNotFoundException(id));
        webhookRepository.save(existing.toBuilder()
                .active(active)
                .updatedAt(Instant.now())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<WebhookDelivery> getDeliveries(Long webhookId, PageRequest pageRequest) {
        if (webhookRepository.findById(webhookId).isEmpty()) {
            throw new WebhookNotFoundException(webhookId);
        }
        return webhookRepository.findDeliveries(webhookId, pageRequest);
    }
}
