package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Intervenant;

import java.util.List;

public interface IntervenantQueryUseCase {

    List<Intervenant> listByProject(Long projectId);

    Intervenant getById(Long id);
}
