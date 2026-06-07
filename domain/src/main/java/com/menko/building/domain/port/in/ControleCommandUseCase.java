package com.menko.building.domain.port.in;

import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.valueobject.ControleStatut;

import java.time.LocalDate;

public interface ControleCommandUseCase {

    record CreateControleCommand(
            Long           projectId,
            Long           materiauId,
            Long           controleurId,
            String         typeMateriau,
            LocalDate      dateControle,
            String         observations,
            ControleStatut statut
    ) {}

    record UpdateControleCommand(
            Long           controleId,
            String         typeMateriau,
            LocalDate      dateControle,
            String         observations,
            ControleStatut statut
    ) {}

    ControleMateriau createControle(CreateControleCommand command);

    ControleMateriau updateControle(UpdateControleCommand command);
}
