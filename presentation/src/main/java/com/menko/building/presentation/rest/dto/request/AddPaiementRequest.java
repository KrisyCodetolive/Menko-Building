package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AddPaiementRequest(
        @NotNull @DecimalMin("0.01") BigDecimal montant,
        @NotNull                     LocalDate  datePaiement,
        @Size(max = 100)             String     reference
) {}
