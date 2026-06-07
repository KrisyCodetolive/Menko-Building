package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateDevisRequest(
        @NotNull                          Long       projectId,
        @NotBlank @Size(max = 200)        String     clientName,
        @Size(max = 2000)                 String     description,
        @NotNull @DecimalMin("0.00")      BigDecimal montantHt,
        @DecimalMin("0.00")
        @DecimalMax("100.00")             BigDecimal tauxTva
) {}
