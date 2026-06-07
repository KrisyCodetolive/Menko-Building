package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.StatutLivraison;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ChangeStatutLivraisonRequest(
        @NotNull StatutLivraison statut,
        LocalDate dateLivraisonReelle
) {}
