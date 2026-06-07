package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.Optional;

public interface NotificationRepositoryPort {

    Optional<Notification> findById(Long id);

    PageResult<Notification> findByUser(Long userId, Boolean lue, PageRequest pageRequest);

    long countUnread(Long userId);

    Notification save(Notification notification);

    void markAllReadForUser(Long userId);
}
