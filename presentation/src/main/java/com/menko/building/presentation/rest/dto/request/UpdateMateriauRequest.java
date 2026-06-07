package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.Unite;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record UpdateMateriauRequest(
        String     reference,
        String     description,
        @DecimalMin("0.0") BigDecimal quantiteDeclaree,
        Unite      unite,
        @DecimalMin("0.0") BigDecimal seuilAlerte
) {}
