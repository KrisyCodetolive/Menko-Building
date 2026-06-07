package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Unite;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class LigneDQE {

    private Long       id;
    private Long       dqeVersionId;
    private Long       projectId;
    private String     reference;
    private String     description;
    private BigDecimal quantiteEstimee;
    private Unite      unite;
    private BigDecimal prixUnitaire;
    private BigDecimal coutTotal;
    private int        ordre;
    private Instant    createdAt;
    private Instant    updatedAt;
}
