package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Devis;

import java.math.BigDecimal;

public interface DevisCommandUseCase {

    record CreateDevisCommand(
            Long       projectId,
            String     clientName,
            String     description,
            BigDecimal montantHt,
            BigDecimal tauxTva,
            Long       createdByUserId
    ) {}

    record UpdateDevisCommand(
            Long       id,
            String     clientName,
            String     description,
            BigDecimal montantHt,
            BigDecimal tauxTva
    ) {}

    Devis createDevis(CreateDevisCommand command);

    Devis updateDevis(UpdateDevisCommand command);

    Devis updateStatut(Long id, String newStatut);

    void deleteDevis(Long id);
}
