package com.menko.building.application.usecase;

import com.menko.building.domain.exception.WebhookNotFoundException;
import com.menko.building.domain.model.Webhook;
import com.menko.building.domain.model.WebhookDelivery;
import com.menko.building.domain.port.in.WebhookUseCase.CreateWebhookCommand;
import com.menko.building.domain.port.in.WebhookUseCase.UpdateWebhookCommand;
import com.menko.building.domain.port.out.WebhookRepositoryPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookUseCaseImplTest {

    @Mock WebhookRepositoryPort webhookRepository;

    @InjectMocks WebhookUseCaseImpl sut;

    private Webhook existingWebhook;

    @BeforeEach
    void setUp() {
        existingWebhook = Webhook.builder()
                .id(1L).name("Test Hook").url("https://example.com/hook")
                .events(List.of("PROJECT_CREATED")).secret("mysecret")
                .active(true).createdBy(1L)
                .createdAt(Instant.now()).updatedAt(Instant.now()).build();
    }

    @Test
    void createWebhook_validCommand_savesWebhook() {
        when(webhookRepository.save(any())).thenReturn(existingWebhook);

        CreateWebhookCommand cmd = new CreateWebhookCommand(
                "Test Hook", "https://example.com/hook",
                List.of("PROJECT_CREATED"), "mysecret", 1L);
        Webhook result = sut.createWebhook(cmd);

        assertThat(result.isActive()).isTrue();
        assertThat(result.getName()).isEqualTo("Test Hook");
        verify(webhookRepository).save(any());
    }

    @Test
    void updateWebhook_existingWebhook_updatesFields() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));
        Webhook updated = existingWebhook.toBuilder().name("Updated Hook").build();
        when(webhookRepository.save(any())).thenReturn(updated);

        UpdateWebhookCommand cmd = new UpdateWebhookCommand(1L, "Updated Hook", null, null, null, null);
        Webhook result = sut.updateWebhook(cmd);

        assertThat(result.getName()).isEqualTo("Updated Hook");
    }

    @Test
    void updateWebhook_notFound_throwsException() {
        when(webhookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.updateWebhook(
                new UpdateWebhookCommand(99L, null, null, null, null, null)))
                .isInstanceOf(WebhookNotFoundException.class);
    }

    @Test
    void updateWebhook_emptySecret_keepsExistingSecret() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));
        when(webhookRepository.save(any())).thenReturn(existingWebhook);

        UpdateWebhookCommand cmd = new UpdateWebhookCommand(1L, null, null, null, "", null);
        sut.updateWebhook(cmd);

        verify(webhookRepository).save(argThat(w -> "mysecret".equals(w.getSecret())));
    }

    @Test
    void deleteWebhook_existing_deletesFromRepository() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));

        sut.deleteWebhook(1L);

        verify(webhookRepository).deleteById(1L);
    }

    @Test
    void deleteWebhook_notFound_throwsException() {
        when(webhookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteWebhook(99L))
                .isInstanceOf(WebhookNotFoundException.class);
    }

    @Test
    void getWebhook_existing_returnsWebhook() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));

        Webhook result = sut.getWebhook(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getWebhook_notFound_throwsException() {
        when(webhookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getWebhook(99L))
                .isInstanceOf(WebhookNotFoundException.class);
    }

    @Test
    void listWebhooks_delegatesToRepository() {
        PageResult<Webhook> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(webhookRepository.findAll(any())).thenReturn(page);

        PageResult<Webhook> result = sut.listWebhooks(PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }

    @Test
    void toggleWebhook_deactivate_setsInactive() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));
        when(webhookRepository.save(any())).thenReturn(existingWebhook.toBuilder().active(false).build());

        sut.toggleWebhook(1L, false);

        verify(webhookRepository).save(argThat(w -> !w.isActive()));
    }

    @Test
    void getDeliveries_notFound_throwsException() {
        when(webhookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getDeliveries(99L, PageRequest.of(0, 20)))
                .isInstanceOf(WebhookNotFoundException.class);
    }

    @Test
    void getDeliveries_existing_returnsPaginatedDeliveries() {
        when(webhookRepository.findById(1L)).thenReturn(Optional.of(existingWebhook));
        PageResult<WebhookDelivery> page = PageResult.of(Collections.emptyList(), 0, 20, 0L);
        when(webhookRepository.findDeliveries(eq(1L), any())).thenReturn(page);

        PageResult<WebhookDelivery> result = sut.getDeliveries(1L, PageRequest.of(0, 20));

        assertThat(result.totalElements()).isZero();
    }
}
