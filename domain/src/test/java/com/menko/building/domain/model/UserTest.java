package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

class UserTest {

    private Role adminRole;
    private User activeUser;

    @BeforeEach
    void setUp() {
        Permission perm = Permission.builder().id(1L).name("PROJECT_READ").build();
        adminRole = Role.builder().id(1L).name("ADMIN").permissions(Set.of(perm)).build();
        activeUser = User.builder()
                .id(1L).email(new Email("test@menko.com")).passwordHash("hash")
                .firstName("Jean").lastName("Dupont").role(adminRole)
                .active(true).failedLoginCount(0).createdAt(Instant.now()).build();
    }

    @Test
    void isLocked_noLockedUntil_returnsFalse() {
        assertThat(activeUser.isLocked()).isFalse();
    }

    @Test
    void isLocked_lockedUntilFuture_returnsTrue() {
        User locked = activeUser.toBuilder().lockedUntil(Instant.now().plusSeconds(1800)).build();
        assertThat(locked.isLocked()).isTrue();
    }

    @Test
    void isLocked_lockedUntilPast_returnsFalse() {
        User expired = activeUser.toBuilder().lockedUntil(Instant.now().minusSeconds(60)).build();
        assertThat(expired.isLocked()).isFalse();
    }

    @Test
    void canAttemptLogin_activeAndNotLocked_returnsTrue() {
        assertThat(activeUser.canAttemptLogin()).isTrue();
    }

    @Test
    void canAttemptLogin_inactive_returnsFalse() {
        User inactive = activeUser.toBuilder().active(false).build();
        assertThat(inactive.canAttemptLogin()).isFalse();
    }

    @Test
    void canAttemptLogin_locked_returnsFalse() {
        User locked = activeUser.toBuilder().lockedUntil(Instant.now().plusSeconds(1800)).build();
        assertThat(locked.canAttemptLogin()).isFalse();
    }

    @Test
    void hasPermission_existingPermission_returnsTrue() {
        assertThat(activeUser.hasPermission("PROJECT_READ")).isTrue();
    }

    @Test
    void hasPermission_missingPermission_returnsFalse() {
        assertThat(activeUser.hasPermission("PROJECT_DELETE")).isFalse();
    }

    @Test
    void hasPermission_nullRole_returnsFalse() {
        User noRole = activeUser.toBuilder().role(null).build();
        assertThat(noRole.hasPermission("PROJECT_READ")).isFalse();
    }

    @Test
    void isPasswordResetTokenValid_validToken_returnsTrue() {
        User withToken = activeUser.toBuilder()
                .passwordResetToken("my-token")
                .passwordResetTokenExpiry(Instant.now().plusSeconds(3600)).build();
        assertThat(withToken.isPasswordResetTokenValid("my-token")).isTrue();
    }

    @Test
    void isPasswordResetTokenValid_wrongToken_returnsFalse() {
        User withToken = activeUser.toBuilder()
                .passwordResetToken("my-token")
                .passwordResetTokenExpiry(Instant.now().plusSeconds(3600)).build();
        assertThat(withToken.isPasswordResetTokenValid("wrong-token")).isFalse();
    }

    @Test
    void isPasswordResetTokenValid_expiredToken_returnsFalse() {
        User withExpired = activeUser.toBuilder()
                .passwordResetToken("my-token")
                .passwordResetTokenExpiry(Instant.now().minusSeconds(60)).build();
        assertThat(withExpired.isPasswordResetTokenValid("my-token")).isFalse();
    }

    @Test
    void isPasswordResetTokenValid_nullToken_returnsFalse() {
        assertThat(activeUser.isPasswordResetTokenValid("any-token")).isFalse();
    }

    @Test
    void toUserId_returnsUserId() {
        assertThat(activeUser.toUserId().value()).isEqualTo(1L);
    }

    @Test
    void getFullName_concatenatesFirstAndLastName() {
        assertThat(activeUser.getFullName()).isEqualTo("Jean Dupont");
    }

    @Test
    void incrementFailedLoginCount_incrementsByOne() {
        User result = activeUser.incrementFailedLoginCount();
        assertThat(result.getFailedLoginCount()).isEqualTo(1);
    }

    @Test
    void resetLoginFailures_clearsCountAndLock() {
        User locked = activeUser.toBuilder()
                .failedLoginCount(5).lockedUntil(Instant.now().plusSeconds(1800)).build();
        User result = locked.resetLoginFailures();
        assertThat(result.getFailedLoginCount()).isZero();
        assertThat(result.getLockedUntil()).isNull();
    }

    @Test
    void lockUntil_setsLockInstant() {
        Instant until = Instant.now().plusSeconds(1800);
        User result = activeUser.lockUntil(until);
        assertThat(result.getLockedUntil()).isEqualTo(until);
    }

    @Test
    void recordLogin_resetsFailuresAndSetsLastLogin() {
        Instant now = Instant.now();
        User withFailures = activeUser.toBuilder().failedLoginCount(3).build();
        User result = withFailures.recordLogin(now);
        assertThat(result.getLastLoginAt()).isEqualTo(now);
        assertThat(result.getFailedLoginCount()).isZero();
        assertThat(result.getLockedUntil()).isNull();
    }

    @Test
    void withPasswordResetToken_setsTokenAndExpiry() {
        Instant expiry = Instant.now().plusSeconds(3600);
        User result = activeUser.withPasswordResetToken("new-token", expiry);
        assertThat(result.getPasswordResetToken()).isEqualTo("new-token");
        assertThat(result.getPasswordResetTokenExpiry()).isEqualTo(expiry);
    }

    @Test
    void clearPasswordResetToken_removesToken() {
        User withToken = activeUser.toBuilder()
                .passwordResetToken("token").passwordResetTokenExpiry(Instant.now()).build();
        User result = withToken.clearPasswordResetToken();
        assertThat(result.getPasswordResetToken()).isNull();
        assertThat(result.getPasswordResetTokenExpiry()).isNull();
    }

    @Test
    void withNewPassword_updatesPasswordHash() {
        User result = activeUser.withNewPassword("newHash");
        assertThat(result.getPasswordHash()).isEqualTo("newHash");
    }
}
