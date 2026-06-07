package com.menko.building.bootstrap;

import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

class MenkoBuildingApplicationTest extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // Vérifie que le contexte Spring Boot démarre correctement
        // avec PostgreSQL réel (Testcontainers), Flyway, JWT, RBAC
    }
}
