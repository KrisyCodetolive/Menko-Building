package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.UserId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class RefreshToken {

    private final Long   id;
    private final String tokenHash;
    private final UserId userId;
    private final Instant expiresAt;
    private final boolean revoked;
    private final Instant revokedAt;
    private final String  ipAddress;
    private final String  userAgent;
    private final Instant createdAt;

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public boolean isValid() {
        return !revoked && !isExpired();
    }

    public RefreshToken revoke() {
        return toBuilder().revoked(true).revokedAt(Instant.now()).build();
    }
}
