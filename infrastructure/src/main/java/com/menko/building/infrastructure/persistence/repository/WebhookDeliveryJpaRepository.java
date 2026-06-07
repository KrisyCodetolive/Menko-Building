package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.WebhookDeliveryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookDeliveryJpaRepository extends JpaRepository<WebhookDeliveryEntity, Long> {

    Page<WebhookDeliveryEntity> findByWebhookId(Long webhookId, Pageable pageable);
}
