package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.valueobject.TypeNotification;

public interface NotificationCommandUseCase {

    record CreateNotificationCommand(
            Long             userId,
            TypeNotification type,
            String           titre,
            String           message,
            Long             projectId
    ) {}

    Notification creerNotification(CreateNotificationCommand command);

    void marquerLue(Long notificationId, Long userId);

    void marquerToutesLues(Long userId);
}
