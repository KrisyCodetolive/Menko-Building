package com.menko.building.infrastructure.config;

import com.menko.building.domain.port.in.UserCommandUseCase;
import com.menko.building.infrastructure.persistence.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UserJpaRepository  userJpaRepository;
    private final UserCommandUseCase userCommandUseCase;

    @Value("${app.admin.email:admin@menko-building.com}")
    private String adminEmail;

    @Value("${app.admin.password:Admin@123}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (userJpaRepository.existsByEmail(adminEmail)) {
            log.debug("Utilisateur admin déjà présent, initialisation ignorée");
            return;
        }
        try {
            userCommandUseCase.createUser(new UserCommandUseCase.CreateCommand(
                    adminEmail, adminPassword, "Admin", "Menko", "ADMIN"
            ));
            log.info("Utilisateur admin créé : {}", adminEmail);
        } catch (Exception e) {
            log.warn("Initialisation admin échouée : {}", e.getMessage());
        }
    }
}
