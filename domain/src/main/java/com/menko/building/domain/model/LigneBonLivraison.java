package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Unite;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class LigneBonLivraison {

    private Long       id;
    private Long       bonLivraisonId;
    private Long       materiauId;
    private String     referenceMateriau;
    private String     description;
    private BigDecimal quantite;
    private Unite      unite;
    private BigDecimal quantiteRecue;
    private Instant    createdAt;
}
