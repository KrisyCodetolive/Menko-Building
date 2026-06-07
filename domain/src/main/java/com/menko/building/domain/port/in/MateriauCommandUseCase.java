package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.domain.valueobject.Unite;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface MateriauCommandUseCase {

    record CreateMateriauCommand(
            Long       projectId,
            String     reference,
            String     description,
            BigDecimal quantiteDeclaree,
            Unite      unite,
            BigDecimal seuilAlerte
    ) {}

    record UpdateMateriauCommand(
            Long       materiauId,
            String     reference,
            String     description,
            BigDecimal quantiteDeclaree,
            Unite      unite,
            BigDecimal seuilAlerte
    ) {}

    record AddUtilisationCommand(
            Long       materiauId,
            BigDecimal quantite,
            LocalDate  dateUtilisation,
            String     notes,
            Long       enregistrePar
    ) {}

    Materiau createMateriau(CreateMateriauCommand command);

    Materiau updateMateriau(UpdateMateriauCommand command);

    void deleteMateriau(Long materiauId);

    MateriauUtilisation addUtilisation(AddUtilisationCommand command);
}
