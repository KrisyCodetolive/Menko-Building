package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateProjectRequest(

        @NotBlank(message = "Le nom du projet est requis")
        @Size(max = 255, message = "Le nom ne doit pas dépasser 255 caractères")
        String name,

        @NotBlank(message = "Le nom du client est requis")
        @Size(max = 255, message = "Le nom du client ne doit pas dépasser 255 caractères")
        String clientName,

        @Size(max = 500, message = "La localisation ne doit pas dépasser 500 caractères")
        String location,

        String description,

        LocalDate startDate,

        LocalDate plannedEndDate
) {}
