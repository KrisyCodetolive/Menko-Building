package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder(toBuilder = true)
public class Paiement {

    private Long       id;
    private Long       factureId;
    private BigDecimal montant;
    private LocalDate  datePaiement;
    private String     reference;
    private Long       createdByUserId;
    private Instant    createdAt;
}
