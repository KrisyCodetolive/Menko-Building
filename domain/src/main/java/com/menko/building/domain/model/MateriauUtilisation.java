package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder(toBuilder = true)
public class MateriauUtilisation {

    private Long       id;
    private Long       materiauId;
    private BigDecimal quantite;
    private LocalDate  dateUtilisation;
    private String     notes;
    private Long       enregistrePar;
    private Instant    createdAt;
}
