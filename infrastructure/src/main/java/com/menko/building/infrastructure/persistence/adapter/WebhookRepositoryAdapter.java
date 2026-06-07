package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.port.out.WebhookRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.infrastructure.persistence.entity.WebhookDeliveryEntity;
import com.menko.building.infrastructure.persistence.entity.WebhookEntity;
import com.menko.building.infrastructure.persistence.repository.WebhookDeliveryJpaRepository;
import com.menko.building.infrastructure.persistence.repository.WebhookJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class WebhookRepositoryAdapter implements WebhookRepositoryPort {

    private final WebhookJpaRepository         webhookJpaRepository;
    private final WebhookDeliveryJpaRepository deliveryJpaRepository;

    @Override
    public Webhook save(Webhook webhook) {
        return toDomain(webhookJpaRepository.save(toEntity(webhook)));
    }

    @Override
    public Optional<Webhook> findById(Long id) {
        return webhookJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public PageResult<Webhook> findAll(PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<WebhookEntity> page = webhookJpaRepository.findAll(pageable);
        return PageResult.of(
                page.getContent().stream().map(this::toDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    @Override
    public void deleteById(Long id) {
        webhookJpaRepository.deleteById(id);
    }

    @Override
    public List<Webhook> findAllActive() {
        return webhookJpaRepository.findByActiveTrue().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Webhook> findAllActiveByEvent(String eventType) {
        return webhookJpaRepository.findByActiveTrue().stream()
                .map(this::toDomain)
                .filter(w -> w.subscribesTo(eventType))
                .collect(Collectors.toList());
    }

    @Override
    public WebhookDelivery saveDelivery(WebhookDelivery delivery) {
        return toDeliveryDomain(deliveryJpaRepository.save(toDeliveryEntity(delivery)));
    }

    @Override
    public PageResult<WebhookDelivery> findDeliveries(Long webhookId, PageRequest pageRequest) {
        org.springframework.data.domain.PageRequest pageable = toSpringPageable(pageRequest);
        Page<WebhookDeliveryEntity> page = deliveryJpaRepository.findByWebhookId(webhookId, pageable);
        return PageResult.of(
                page.getContent().stream().map(this::toDeliveryDomain).collect(Collectors.toList()),
                pageRequest.page(),
                pageRequest.size(),
                page.getTotalElements()
        );
    }

    // ===== mapping helpers =====

    private Webhook toDomain(WebhookEntity e) {
        List<String> events = e.getEvents() != null && !e.getEvents().isBlank()
                ? Arrays.asList(e.getEvents().split(","))
                : List.of();
        return Webhook.builder()
                .id(e.getId())
                .name(e.getName())
                .url(e.getUrl())
                .events(events)
                .secret(e.getSecretHash())
                .active(e.isActive())
                .createdBy(e.getCreatedBy())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private WebhookEntity toEntity(Webhook w) {
        String events = w.getEvents() != null ? String.join(",", w.getEvents()) : "";
        return WebhookEntity.builder()
                .id(w.getId())
                .name(w.getName())
                .url(w.getUrl())
                .events(events)
                .secretHash(w.getSecret())
                .active(w.isActive())
                .createdBy(w.getCreatedBy())
                .createdAt(w.getCreatedAt())
                .updatedAt(w.getUpdatedAt())
                .build();
    }

    private WebhookDelivery toDeliveryDomain(WebhookDeliveryEntity e) {
        return WebhookDelivery.builder()
                .id(e.getId())
                .webhookId(e.getWebhookId())
                .eventType(e.getEventType())
                .payload(e.getPayload())
                .responseStatus(e.getResponseStatus())
                .responseBody(e.getResponseBody())
                .success(e.isSuccess())
                .attemptCount(e.getAttemptCount())
                .deliveredAt(e.getDeliveredAt())
                .build();
    }

    private WebhookDeliveryEntity toDeliveryEntity(WebhookDelivery d) {
        return WebhookDeliveryEntity.builder()
                .id(d.getId())
                .webhookId(d.getWebhookId())
                .eventType(d.getEventType())
                .payload(d.getPayload())
                .responseStatus(d.getResponseStatus())
                .responseBody(d.getResponseBody())
                .success(d.isSuccess())
                .attemptCount(d.getAttemptCount())
                .deliveredAt(d.getDeliveredAt() != null ? d.getDeliveredAt() : Instant.now())
                .build();
    }

    private org.springframework.data.domain.PageRequest toSpringPageable(PageRequest pageRequest) {
        Sort sort = "asc".equalsIgnoreCase(pageRequest.sortDirection())
                ? Sort.by(pageRequest.sortBy()).ascending()
                : Sort.by(pageRequest.sortBy()).descending();
        return org.springframework.data.domain.PageRequest.of(pageRequest.page(), pageRequest.size(), sort);
    }
}
