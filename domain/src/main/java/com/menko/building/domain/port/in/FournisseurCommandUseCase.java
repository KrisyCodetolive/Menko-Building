package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Fournisseur;

public interface FournisseurCommandUseCase {

    record CreateFournisseurCommand(
            String nom,
            String siret,
            String email,
            String telephone,
            String adresse,
            String notes
    ) {}

    record UpdateFournisseurCommand(
            Long   fournisseurId,
            String nom,
            String siret,
            String email,
            String telephone,
            String adresse,
            String notes,
            boolean active
    ) {}

    Fournisseur createFournisseur(CreateFournisseurCommand command);

    Fournisseur updateFournisseur(UpdateFournisseurCommand command);

    void deleteFournisseur(Long fournisseurId);
}
