package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateBonLivraisonRequest(
        @NotNull Long      fournisseurId,
        @NotNull LocalDate dateLivraisonPrevue,
        String notes
) {}
