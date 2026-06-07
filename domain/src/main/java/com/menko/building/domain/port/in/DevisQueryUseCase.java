package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Devis;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface DevisQueryUseCase {

    record DevisFilter(Long projectId, String statut) {}

    PageResult<Devis> listDevis(DevisFilter filter, PageRequest pageRequest);

    Devis getDevisById(Long id);

    byte[] exportToPdf(Long devisId, String projectName, String projectLocation);
}
