package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;

public record FournisseurResponse(
        Long    id,
        String  nom,
        String  siret,
        String  email,
        String  telephone,
        String  adresse,
        String  notes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {}
