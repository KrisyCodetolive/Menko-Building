package com.menko.building.application.usecase;

import com.menko.building.domain.port.in.ForgotPasswordUseCase;
import com.menko.building.domain.port.out.NotificationPort;
import com.menko.building.domain.port.out.TokenGeneratorPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.Email;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class ForgotPasswordUseCaseImpl implements ForgotPasswordUseCase {

    private static final Duration RESET_TOKEN_VALIDITY = Duration.ofHours(1);

    private final UserRepositoryPort userRepository;
    private final TokenGeneratorPort tokenGenerator;
    private final NotificationPort   notification;

    @Override
    public void requestPasswordReset(String emailStr) {
        Email email;
        try {
            email = new Email(emailStr);
        } catch (IllegalArgumentException e) {
            // Sécurité : ne pas révéler si l'email est invalide
            return;
        }

        userRepository.findByEmail(email).ifPresent(user -> {
            if (!user.isActive()) {
                return;
            }
            String resetToken = tokenGenerator.generatePasswordResetToken();
            userRepository.save(
                user.withPasswordResetToken(resetToken, Instant.now().plus(RESET_TOKEN_VALIDITY))
            );
            notification.sendPasswordResetEmail(email.value(), resetToken, user.getFullName());
        });
    }
}
