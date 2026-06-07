package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.UserId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AuditEntry {

    private final Long   id;
    private final UserId userId;
    private final String action;
    private final String entityType;
    private final String entityId;
    private final String oldValue;    // JSON sérialisé
    private final String newValue;    // JSON sérialisé
    private final String ipAddress;
    private final String userAgent;
    private final boolean success;
    private final String errorMessage;
    private final Instant createdAt;

    // ===== Factories pour les événements d'authentification =====

    public static AuditEntry loginSuccess(UserId userId, String ipAddress, String userAgent) {
        return AuditEntry.builder()
                .userId(userId)
                .action("LOGIN")
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .success(true)
                .createdAt(Instant.now())
                .build();
    }

    public static AuditEntry loginFailure(String email, String ipAddress, String userAgent, String reason) {
        return AuditEntry.builder()
                .action("LOGIN_FAILED")
                .entityType("User")
                .entityId(email)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .success(false)
                .errorMessage(reason)
                .createdAt(Instant.now())
                .build();
    }

    public static AuditEntry logout(UserId userId, String ipAddress, String userAgent) {
        return AuditEntry.builder()
                .userId(userId)
                .action("LOGOUT")
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .success(true)
                .createdAt(Instant.now())
                .build();
    }

    public static AuditEntry passwordReset(UserId userId) {
        return AuditEntry.builder()
                .userId(userId)
                .action("PASSWORD_RESET")
                .entityType("User")
                .entityId(userId.toString())
                .success(true)
                .createdAt(Instant.now())
                .build();
    }
}
