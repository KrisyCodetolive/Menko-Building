package com.menko.building.domain.port.out;

import java.math.BigDecimal;
import java.util.List;

public interface ExcelImportPort {

    record ImportedLigne(
            String     reference,
            String     description,
            BigDecimal quantiteEstimee,
            String     unite,
            BigDecimal prixUnitaire,
            int        ordre
    ) {}

    List<ImportedLigne> importDqeFromExcel(byte[] excelData);
}
