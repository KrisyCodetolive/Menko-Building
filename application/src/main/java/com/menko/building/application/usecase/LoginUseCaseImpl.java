package com.menko.building.application.usecase;

import com.menko.building.application.service.TokenHashUtil;
import com.menko.building.domain.exception.*;
import com.menko.building.domain.model.*;
import com.menko.building.domain.port.in.LoginUseCase;
import com.menko.building.domain.port.out.*;
import com.menko.building.domain.valueobject.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class LoginUseCaseImpl implements LoginUseCase {

    private static final int      MAX_FAILED_ATTEMPTS         = 5;
    private static final Duration LOCKOUT_DURATION            = Duration.ofMinutes(30);
    private static final long     REFRESH_TOKEN_VALIDITY_DAYS = 7L;
    private static final long     ACCESS_TOKEN_SECONDS        = 900L;

    private final UserRepositoryPort         userRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final AuditLogRepositoryPort     auditLogRepository;
    private final PasswordHashPort           passwordHash;
    private final TokenGeneratorPort         tokenGenerator;

    @Override
    @Transactional(noRollbackFor = DomainException.class)
    public Result login(Command command) {
        Email email = parseEmail(command.email(), command.ipAddress(), command.userAgent());
        User  user  = findUser(email, command.email(), command.ipAddress(), command.userAgent());

        validateAccountStatus(user, command.email(), command.ipAddress(), command.userAgent());
        verifyPassword(user, command.password(), command.email(), command.ipAddress(), command.userAgent());

        return completeLogin(user, command.ipAddress(), command.userAgent());
    }

    private Email parseEmail(String emailStr, String ip, String ua) {
        try {
            return new Email(emailStr);
        } catch (IllegalArgumentException e) {
            saveFailureAudit(emailStr, ip, ua, "Format email invalide");
            throw new InvalidCredentialsException();
        }
    }

    private User findUser(Email email, String emailStr, String ip, String ua) {
        return userRepository.findByEmail(email).orElseThrow(() -> {
            saveFailureAudit(emailStr, ip, ua, "Utilisateur introuvable");
            return new InvalidCredentialsException();
        });
    }

    private void validateAccountStatus(User user, String emailStr, String ip, String ua) {
        if (!user.isActive()) {
            saveFailureAudit(emailStr, ip, ua, "Compte désactivé");
            throw new AccountDisabledException();
        }
        if (user.isLocked()) {
            saveFailureAudit(emailStr, ip, ua, "Compte verrouillé");
            throw new AccountLockedException(user.getLockedUntil());
        }
    }

    private void verifyPassword(User user, String rawPassword, String emailStr, String ip, String ua) {
        if (passwordHash.matches(rawPassword, user.getPasswordHash())) {
            return;
        }
        User updated = user.incrementFailedLoginCount();
        if (updated.getFailedLoginCount() >= MAX_FAILED_ATTEMPTS) {
            updated = updated.lockUntil(Instant.now().plus(LOCKOUT_DURATION));
        }
        userRepository.save(updated);
        saveFailureAudit(emailStr, ip, ua, "Mot de passe incorrect");
        throw new InvalidCredentialsException();
    }

    private Result completeLogin(User user, String ip, String ua) {
        User loggedIn = user.recordLogin(Instant.now());
        userRepository.save(loggedIn);

        String rawRefreshToken = tokenGenerator.generateRefreshToken();
        RefreshToken token = RefreshToken.builder()
                .userId(loggedIn.toUserId())
                .tokenHash(TokenHashUtil.sha256(rawRefreshToken))
                .expiresAt(Instant.now().plus(Duration.ofDays(REFRESH_TOKEN_VALIDITY_DAYS)))
                .revoked(false)
                .ipAddress(ip)
                .userAgent(ua)
                .createdAt(Instant.now())
                .build();
        refreshTokenRepository.save(token);

        auditLogRepository.save(AuditEntry.loginSuccess(loggedIn.toUserId(), ip, ua));

        String accessToken = tokenGenerator.generateAccessToken(loggedIn);
        Role   role        = loggedIn.getRole();

        return new Result(
                accessToken,
                rawRefreshToken,
                ACCESS_TOKEN_SECONDS,
                new UserInfo(
                        loggedIn.getId(),
                        loggedIn.getEmail().value(),
                        loggedIn.getFirstName(),
                        loggedIn.getLastName(),
                        role != null ? role.getName() : null
                )
        );
    }

    private void saveFailureAudit(String email, String ip, String ua, String reason) {
        auditLogRepository.save(AuditEntry.loginFailure(email, ip, ua, reason));
    }
}
