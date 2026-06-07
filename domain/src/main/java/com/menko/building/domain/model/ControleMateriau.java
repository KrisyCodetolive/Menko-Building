package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.ControleStatut;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder(toBuilder = true)
public class ControleMateriau {

    private Long           id;
    private Long           projectId;
    private Long           materiauId;
    private Long           controleurId;
    private String         typeMateriau;
    private LocalDate      dateControle;
    private String         observations;
    private ControleStatut statut;
    private Instant        createdAt;
    private Instant        updatedAt;
}
