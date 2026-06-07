package com.menko.building.domain.port.in;

import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;

import java.math.BigDecimal;

public interface DQECommandUseCase {

    record CreateDQECommand(
            Long   projectId,
            String notes,
            Long   createdByUserId
    ) {}

    record AddLigneCommand(
            Long       dqeVersionId,
            String     reference,
            String     description,
            BigDecimal quantiteEstimee,
            String     unite,
            BigDecimal prixUnitaire,
            int        ordre
    ) {}

    record UpdateLigneCommand(
            Long       ligneId,
            String     reference,
            String     description,
            BigDecimal quantiteEstimee,
            String     unite,
            BigDecimal prixUnitaire,
            int        ordre
    ) {}

    record ImportDQEFromExcelCommand(Long projectId, byte[] excelData, Long createdByUserId) {}

    DQEVersion createOrRevise(CreateDQECommand command);

    LigneDQE addLigne(AddLigneCommand command);

    LigneDQE updateLigne(UpdateLigneCommand command);

    void deleteLigne(Long ligneId);

    DQEVersion importFromExcel(ImportDQEFromExcelCommand command);
}
