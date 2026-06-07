package com.menko.building.application.usecase;

import com.menko.building.domain.exception.NotificationNotFoundException;
import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.in.NotificationCommandUseCase.CreateNotificationCommand;
import com.menko.building.domain.port.out.NotificationRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.TypeNotification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationUseCaseImplTest {

    @Mock NotificationRepositoryPort notificationRepository;

    @InjectMocks NotificationUseCaseImpl sut;

    private Notification buildNotification(boolean lue) {
        return Notification.builder()
                .id(1L).userId(1L).type(TypeNotification.SYSTEME)
                .titre("Test").message("Message").lue(lue)
                .createdAt(Instant.now()).build();
    }

    @Test
    void creerNotification_validCommand_savesAndReturns() {
        Notification saved = buildNotification(false);
        when(notificationRepository.save(any())).thenReturn(saved);

        CreateNotificationCommand cmd = new CreateNotificationCommand(
                1L, TypeNotification.SYSTEME, "Test", "Message", null);
        Notification result = sut.creerNotification(cmd);

        assertThat(result.isLue()).isFalse();
        assertThat(result.getTitre()).isEqualTo("Test");
        verify(notificationRepository).save(any());
    }

    @Test
    void marquerLue_existingNotification_savesAsRead() {
        Notification unread = buildNotification(false);
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(unread));
        when(notificationRepository.save(any())).thenReturn(unread.toBuilder().lue(true).build());

        sut.marquerLue(1L, 1L);

        verify(notificationRepository).save(argThat(Notification::isLue));
    }

    @Test
    void marquerLue_notFound_throwsException() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.marquerLue(99L, 1L))
                .isInstanceOf(NotificationNotFoundException.class);
    }

    @Test
    void marquerToutesLues_delegatesToRepository() {
        sut.marquerToutesLues(1L);

        verify(notificationRepository).markAllReadForUser(1L);
    }

    @Test
    void listByUser_delegatesToRepository() {
        PageResult<Notification> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(notificationRepository.findByUser(eq(1L), any(), any())).thenReturn(page);

        PageResult<Notification> result = sut.listByUser(1L, false, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void countUnread_delegatesToRepository() {
        when(notificationRepository.countUnread(1L)).thenReturn(5L);

        long count = sut.countUnread(1L);

        assertThat(count).isEqualTo(5L);
    }
}
