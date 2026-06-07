package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface FactureCommandUseCase {

    record AddPaiementCommand(
            Long       factureId,
            BigDecimal montant,
            LocalDate  datePaiement,
            String     reference,
            Long       createdByUserId
    ) {}

    Facture createFromDevis(Long devisId, Long createdByUserId);

    Paiement addPaiement(AddPaiementCommand command);
}
