package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

import java.util.List;

public interface FactureQueryUseCase {

    record FactureFilter(Long projectId, Long devisId, String statutPaiement) {}

    PageResult<Facture> listFactures(FactureFilter filter, PageRequest pageRequest);

    Facture getFactureById(Long id);

    List<Paiement> getPaiementsByFacture(Long factureId);

    byte[] exportToPdf(Long factureId, String projectName, String projectLocation);
}
