package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.UserId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class User {

    private final Long    id;
    private final Email   email;
    private final String  passwordHash;
    private final String  firstName;
    private final String  lastName;
    private final Role    role;
    private final boolean active;
    private final int     failedLoginCount;
    private final Instant lockedUntil;
    private final Instant lastLoginAt;
    private final String  passwordResetToken;
    private final Instant passwordResetTokenExpiry;
    private final Instant createdAt;
    private final Instant updatedAt;

    // ===== Business logic =====

    public boolean isLocked() {
        return lockedUntil != null && Instant.now().isBefore(lockedUntil);
    }

    public boolean canAttemptLogin() {
        return active && !isLocked();
    }

    public boolean hasPermission(String permissionName) {
        return role != null && role.hasPermission(permissionName);
    }

    public boolean isPasswordResetTokenValid(String token) {
        return passwordResetToken != null
                && passwordResetToken.equals(token)
                && passwordResetTokenExpiry != null
                && Instant.now().isBefore(passwordResetTokenExpiry);
    }

    public UserId toUserId() {
        return new UserId(id);
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    // ===== Immutable state transitions =====

    public User incrementFailedLoginCount() {
        return toBuilder().failedLoginCount(this.failedLoginCount + 1).build();
    }

    public User resetLoginFailures() {
        return toBuilder().failedLoginCount(0).lockedUntil(null).build();
    }

    public User lockUntil(Instant until) {
        return toBuilder().lockedUntil(until).build();
    }

    public User recordLogin(Instant loginAt) {
        return toBuilder().lastLoginAt(loginAt).failedLoginCount(0).lockedUntil(null).build();
    }

    public User withPasswordResetToken(String token, Instant expiry) {
        return toBuilder().passwordResetToken(token).passwordResetTokenExpiry(expiry).build();
    }

    public User clearPasswordResetToken() {
        return toBuilder().passwordResetToken(null).passwordResetTokenExpiry(null).build();
    }

    public User withNewPassword(String newPasswordHash) {
        return toBuilder().passwordHash(newPasswordHash).build();
    }
}
