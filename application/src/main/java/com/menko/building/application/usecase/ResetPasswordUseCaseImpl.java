package com.menko.building.application.usecase;

import com.menko.building.domain.exception.InvalidPasswordException;
import com.menko.building.domain.exception.InvalidTokenException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.ResetPasswordUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.PasswordHashPort;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ResetPasswordUseCaseImpl implements ResetPasswordUseCase {

    private final UserRepositoryPort         userRepository;
    private final PasswordHashPort           passwordHash;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final AuditLogRepositoryPort     auditLogRepository;

    @Override
    public void resetPassword(Command command) {
        validatePasswordStrength(command.newPassword());

        User user = userRepository.findByPasswordResetToken(command.token())
                .filter(u -> u.isPasswordResetTokenValid(command.token()))
                .orElseThrow(() -> new InvalidTokenException("Token de réinitialisation invalide ou expiré"));

        String newHash  = passwordHash.encode(command.newPassword());
        User   updated  = user.withNewPassword(newHash).clearPasswordResetToken();
        userRepository.save(updated);

        // Révocation de toutes les sessions actives par sécurité
        refreshTokenRepository.revokeAllByUserId(updated.getId());

        auditLogRepository.save(AuditEntry.passwordReset(updated.toUserId()));
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < 8) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins 8 caractères");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins une majuscule");
        }
        if (!password.matches(".*[0-9].*")) {
            throw new InvalidPasswordException("Le mot de passe doit contenir au moins un chiffre");
        }
    }
}
