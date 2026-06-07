package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.DevisStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Devis {

    private Long         id;
    private String       devisNumber;
    private Long         projectId;
    private String       clientName;
    private String       description;
    private BigDecimal   montantHt;
    private BigDecimal   tauxTva;
    private BigDecimal   montantTtc;
    private DevisStatus  statut;
    private Long         createdByUserId;
    private Instant      createdAt;
    private Instant      updatedAt;

    public boolean canTransitionTo(DevisStatus target) {
        return switch (this.statut) {
            case BROUILLON -> target == DevisStatus.ENVOYE;
            case ENVOYE    -> target == DevisStatus.VALIDE || target == DevisStatus.REFUSE;
            default        -> false;
        };
    }
}
