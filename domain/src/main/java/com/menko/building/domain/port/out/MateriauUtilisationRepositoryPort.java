package com.menko.building.domain.port.out;

import com.menko.building.domain.model.MateriauUtilisation;

import java.math.BigDecimal;
import java.util.List;

public interface MateriauUtilisationRepositoryPort {

    List<MateriauUtilisation> findByMateriauId(Long materiauId);

    BigDecimal sumQuantiteByMateriauId(Long materiauId);

    MateriauUtilisation save(MateriauUtilisation utilisation);
}
