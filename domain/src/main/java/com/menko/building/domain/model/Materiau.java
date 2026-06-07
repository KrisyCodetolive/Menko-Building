package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.Unite;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Materiau {

    private Long       id;
    private Long       projectId;
    private String     reference;
    private String     description;
    private BigDecimal quantiteDeclaree;
    private BigDecimal quantiteRestante;
    private Unite      unite;
    private BigDecimal seuilAlerte;
    private Instant    createdAt;
    private Instant    updatedAt;

    public boolean isAlertSeuilBas() {
        return seuilAlerte != null
                && quantiteRestante != null
                && quantiteRestante.compareTo(seuilAlerte) <= 0;
    }

    public Materiau withUtilisation(BigDecimal quantiteUtilisee) {
        BigDecimal newRestante = quantiteRestante.subtract(quantiteUtilisee);
        return this.toBuilder().quantiteRestante(newRestante).build();
    }

    public Materiau withRestante(BigDecimal newRestante) {
        return this.toBuilder().quantiteRestante(newRestante).build();
    }
}
