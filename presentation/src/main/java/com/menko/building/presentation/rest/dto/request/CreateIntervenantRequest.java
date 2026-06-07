package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIntervenantRequest(

        @NotBlank(message = "Le prénom est requis")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Le nom est requis")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Le rôle est requis")
        // CHEF_CHANTIER | RESPONSABLE_LOGISTIQUE | CONTROLEUR_TECHNIQUE | INTERLOCUTEUR_CLIENT | AUTRE
        String role,

        @Size(max = 255)
        String company,

        @Email(message = "Format d'email invalide")
        @Size(max = 255)
        String email,

        @Size(max = 50)
        String phone
) {}
