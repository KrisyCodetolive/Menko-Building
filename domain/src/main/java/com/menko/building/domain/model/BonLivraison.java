package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.StatutLivraison;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder(toBuilder = true)
public class BonLivraison {

    private Long             id;
    private Long             projectId;
    private Long             fournisseurId;
    private String           numero;
    private LocalDate        dateLivraisonPrevue;
    private LocalDate        dateLivraisonReelle;
    private StatutLivraison  statut;
    private String           notes;
    private Long             createdBy;
    private Instant          createdAt;
    private Instant          updatedAt;

    // Chargé à la demande (lignes du bon)
    private List<LigneBonLivraison> lignes;

    public boolean isModifiable() {
        return statut == StatutLivraison.PLANIFIEE;
    }

    public boolean canTransitionTo(StatutLivraison cible) {
        return statut == StatutLivraison.PLANIFIEE && cible != StatutLivraison.PLANIFIEE;
    }
}
