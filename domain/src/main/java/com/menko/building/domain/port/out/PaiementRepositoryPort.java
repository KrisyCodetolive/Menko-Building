package com.menko.building.domain.port.out;

import com.menko.building.domain.model.Paiement;

import java.math.BigDecimal;
import java.util.List;

public interface PaiementRepositoryPort {

    Paiement save(Paiement paiement);

    List<Paiement> findByFactureId(Long factureId);

    BigDecimal sumMontantByFactureId(Long factureId);
}
