package com.menko.building.bootstrap.integration.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.in.NotificationCommandUseCase;
import com.menko.building.domain.port.in.NotificationCommandUseCase.CreateNotificationCommand;
import com.menko.building.domain.valueobject.TypeNotification;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NotificationControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc                    mockMvc;
    @Autowired ObjectMapper               objectMapper;
    @Autowired NotificationCommandUseCase notificationCommandUseCase;

    private String adminToken;
    private Long   adminUserId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken  = loginAsAdmin();
        adminUserId = extractUserIdFromToken(adminToken);
    }

    @Test
    void list_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void countUnread_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/notifications/count-unread"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void list_withAdmin_returnsSuccessfulPage() throws Exception {
        createTestNotification();

        mockMvc.perform(get("/api/v1/notifications")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void countUnread_afterCreateTwo_countIncreasedByAtLeastTwo() throws Exception {
        long before = fetchUnreadCount();
        createTestNotification();
        createTestNotification();
        long after = fetchUnreadCount();
        assertThat(after).isGreaterThanOrEqualTo(before + 2);
    }

    @Test
    void marquerLue_existingNotification_returns200() throws Exception {
        Notification notif = createTestNotification();

        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/lire")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void marquerToutesLues_returns200AndZeroUnread() throws Exception {
        createTestNotification();
        createTestNotification();

        mockMvc.perform(patch("/api/v1/notifications/lire-tout")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(fetchUnreadCount()).isZero();
    }

    // ===== Helpers =====

    private String loginAsAdmin() throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new LoginRequest("admin@menko-building.com", "Admin@123"))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private Long extractUserIdFromToken(String token) throws Exception {
        String payload = new String(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
        return objectMapper.readTree(payload).get("sub").asLong();
    }

    private Notification createTestNotification() {
        return notificationCommandUseCase.creerNotification(new CreateNotificationCommand(
                adminUserId, TypeNotification.SYSTEME, "Test Notification", "Message de test", null));
    }

    private long fetchUnreadCount() throws Exception {
        MvcResult r = mockMvc.perform(get("/api/v1/notifications/count-unread")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("unread").asLong();
    }
}
