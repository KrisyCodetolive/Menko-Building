package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.Unite;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateLigneBonLivraisonRequest(
        Long   materiauId,
        @NotBlank @Size(max = 100) String referenceMateriau,
        @NotBlank @Size(max = 500) String description,
        @NotNull @DecimalMin("0.001") BigDecimal quantite,
        @NotNull Unite  unite,
        @DecimalMin("0") BigDecimal quantiteRecue
) {}
