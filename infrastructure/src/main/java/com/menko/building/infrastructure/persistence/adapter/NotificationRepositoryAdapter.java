package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.out.NotificationRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.TypeNotification;
import com.menko.building.infrastructure.persistence.entity.NotificationEntity;
import com.menko.building.infrastructure.persistence.repository.NotificationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepositoryPort {

    private final NotificationJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Notification> findById(Long id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Notification> findByUser(Long userId, Boolean lue, PageRequest domainPage) {
        org.springframework.data.domain.PageRequest pageable =
                org.springframework.data.domain.PageRequest.of(
                        domainPage.page(), domainPage.size(),
                        Sort.by("createdAt").descending());
        Page<NotificationEntity> page = jpaRepository.findByUserAndLue(userId, lue, pageable);
        return new PageResult<>(
                page.getContent().stream().map(this::toDomain).toList(),
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(),
                page.isFirst(), page.isLast());
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return jpaRepository.countByUserIdAndLueFalse(userId);
    }

    @Override
    @Transactional
    public Notification save(Notification notification) {
        NotificationEntity entity;
        if (notification.getId() != null) {
            entity = jpaRepository.findById(notification.getId())
                    .orElseThrow(() -> new IllegalStateException("Notification introuvable : " + notification.getId()));
        } else {
            entity = new NotificationEntity();
            entity.setCreatedAt(Instant.now());
        }
        entity.setUserId(notification.getUserId());
        entity.setType(notification.getType().name());
        entity.setTitre(notification.getTitre());
        entity.setMessage(notification.getMessage());
        entity.setProjectId(notification.getProjectId());
        entity.setLue(notification.isLue());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void markAllReadForUser(Long userId) {
        jpaRepository.markAllReadForUser(userId);
    }

    private Notification toDomain(NotificationEntity e) {
        return Notification.builder()
                .id(e.getId())
                .userId(e.getUserId())
                .type(TypeNotification.valueOf(e.getType()))
                .titre(e.getTitre())
                .message(e.getMessage())
                .projectId(e.getProjectId())
                .lue(e.isLue())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
