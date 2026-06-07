package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateProjectRequest(

        @Size(max = 255, message = "Le nom ne doit pas dépasser 255 caractères")
        String name,

        @Size(max = 255, message = "Le nom du client ne doit pas dépasser 255 caractères")
        String clientName,

        @Size(max = 500, message = "La localisation ne doit pas dépasser 500 caractères")
        String location,

        String description,

        // ETUDE | EN_COURS | SUSPENDU | TERMINE | ANNULE
        String status,

        LocalDate startDate,

        LocalDate plannedEndDate,

        LocalDate actualEndDate
) {}
