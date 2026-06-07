package com.menko.building.domain.port.out;

import com.menko.building.domain.model.DQEVersion;

public interface ExcelExportPort {
    byte[] exportDqeToExcel(DQEVersion dqeVersion, String projectName);

    byte[] exportRapportAvancement(PdfExportPort.RapportAvancementData data);

    byte[] exportRapportMateriaux(PdfExportPort.RapportMateriauxData data);

    byte[] exportRapportLivraisons(PdfExportPort.RapportLivraisonsData data);

    byte[] exportRapportFinancier(PdfExportPort.RapportFinancierData data);
}
