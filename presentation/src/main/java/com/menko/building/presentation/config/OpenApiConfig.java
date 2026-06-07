package com.menko.building.presentation.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Menko Building API")
                        .description("""
                                API de gestion de projets et chantiers BTP — Menko Building.

                                **Authentication** : JWT Bearer (access token 15min + refresh token 7j avec rotation).

                                Cliquez sur *Authorize* et saisissez votre access token pour tester les endpoints protégés.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Menko Building — Équipe Dev")
                                .email("dev@menko-building.com")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer"))
                .components(new Components()
                        .addSecuritySchemes("Bearer", new SecurityScheme()
                                .name("Authorization")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Access token JWT obtenu via POST /api/v1/auth/login")));
    }
}
