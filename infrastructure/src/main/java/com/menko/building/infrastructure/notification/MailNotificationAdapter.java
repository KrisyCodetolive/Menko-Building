package com.menko.building.infrastructure.notification;

import com.menko.building.domain.port.out.NotificationPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MailNotificationAdapter implements NotificationPort {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:noreply@menko-building.com}")
    private String fromEmail;

    @Value("${app.frontend.url:http://localhost:3000}")
    private String frontendUrl;

    @Override
    public void sendPasswordResetEmail(String toEmail, String resetToken, String fullName) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Réinitialisation de votre mot de passe — Menko Building");
            message.setText(buildResetBody(fullName, resetToken));
            mailSender.send(message);
            log.info("Email de réinitialisation envoyé à {}", toEmail);
        } catch (MailException e) {
            // L'échec d'email ne doit pas bloquer le use case
            log.error("Échec envoi email de réinitialisation à {} : {}", toEmail, e.getMessage());
        }
    }

    private String buildResetBody(String fullName, String resetToken) {
        return """
                Bonjour %s,

                Vous avez demandé la réinitialisation de votre mot de passe Menko Building.

                Cliquez sur le lien suivant pour réinitialiser votre mot de passe (valable 1 heure) :
                %s/reset-password?token=%s

                Si vous n'êtes pas à l'origine de cette demande, ignorez cet email.

                Cordialement,
                L'équipe Menko Building
                """.formatted(fullName, frontendUrl, resetToken);
    }
}
