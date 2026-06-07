package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.FactureStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Facture {

    private Long          id;
    private String        factureNumber;
    private Long          devisId;
    private Long          projectId;
    private BigDecimal    montantHt;
    private BigDecimal    tauxTva;
    private BigDecimal    montantTtc;
    private FactureStatus statutPaiement;
    private Long          createdByUserId;
    private Instant       createdAt;
    private Instant       updatedAt;
}
