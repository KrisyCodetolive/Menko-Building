package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record UpdateLigneRequest(
        @Size(max = 100)            String     reference,
        @Size(max = 500)            String     description,
        @DecimalMin("0.001")        BigDecimal quantiteEstimee,
        String                                 unite,
        @DecimalMin("0.00")         BigDecimal prixUnitaire,
        @Min(0)                     int        ordre
) {}
