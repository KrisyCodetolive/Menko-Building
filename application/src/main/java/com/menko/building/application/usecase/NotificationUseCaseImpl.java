package com.menko.building.application.usecase;

import com.menko.building.domain.exception.NotificationNotFoundException;
import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.in.NotificationCommandUseCase;
import com.menko.building.domain.port.in.NotificationQueryUseCase;
import com.menko.building.domain.port.out.NotificationRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationUseCaseImpl implements NotificationCommandUseCase, NotificationQueryUseCase {

    private final NotificationRepositoryPort notificationRepository;

    @Override
    public Notification creerNotification(CreateNotificationCommand command) {
        Notification notification = Notification.builder()
                .userId(command.userId())
                .type(command.type())
                .titre(command.titre())
                .message(command.message())
                .projectId(command.projectId())
                .lue(false)
                .createdAt(Instant.now())
                .build();
        return notificationRepository.save(notification);
    }

    @Override
    public void marquerLue(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        Notification updated = notification.toBuilder().lue(true).build();
        notificationRepository.save(updated);
    }

    @Override
    public void marquerToutesLues(Long userId) {
        notificationRepository.markAllReadForUser(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Notification> listByUser(Long userId, Boolean lue, PageRequest pageRequest) {
        return notificationRepository.findByUser(userId, lue, pageRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(Long userId) {
        return notificationRepository.countUnread(userId);
    }
}
