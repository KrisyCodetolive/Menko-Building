package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.PhaseType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Builder(toBuilder = true)
public class PlanningPhase {

    private Long        id;
    private Long        projectId;
    private String      nom;
    private PhaseType   type;
    private LocalDate   dateDebut;
    private LocalDate   dateFinPrevue;
    private LocalDate   dateFinReelle;
    private Long        responsableId;
    private int         avancement;
    private String      description;
    private int         ordre;
    private Instant     createdAt;
    private Instant     updatedAt;

    public boolean isEnRetard() {
        return avancement < 100
                && dateFinPrevue != null
                && LocalDate.now().isAfter(dateFinPrevue);
    }
}
