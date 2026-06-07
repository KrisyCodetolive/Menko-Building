package com.menko.building.infrastructure.persistence.repository;

import com.menko.building.infrastructure.persistence.entity.WebhookEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WebhookJpaRepository extends JpaRepository<WebhookEntity, Long> {

    List<WebhookEntity> findByActiveTrue();
}
