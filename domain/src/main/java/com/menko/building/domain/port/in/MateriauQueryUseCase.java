package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;

import java.util.List;

public interface MateriauQueryUseCase {

    List<Materiau> getProjectMateriaux(Long projectId);

    Materiau getMateriauById(Long materiauId);

    List<MateriauUtilisation> getUtilisations(Long materiauId);
}
