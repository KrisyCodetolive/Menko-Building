package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record AddLigneRequest(
        @NotBlank @Size(max = 100)  String     reference,
        @NotBlank @Size(max = 500)  String     description,
        @NotNull @DecimalMin("0.001") BigDecimal quantiteEstimee,
        @NotBlank                   String     unite,
        @NotNull @DecimalMin("0.00") BigDecimal prixUnitaire,
        @Min(1)                     int        ordre
) {}
