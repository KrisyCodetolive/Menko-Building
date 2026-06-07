package com.menko.building.domain.port.in;

public interface RapportUseCase {

    enum FormatRapport { PDF, XLSX, CSV }

    byte[] genererRapportAvancement(Long projectId, FormatRapport format);

    byte[] genererRapportMateriaux(Long projectId, FormatRapport format);

    byte[] genererRapportLivraisons(Long projectId, FormatRapport format);

    byte[] genererRapportFinancier(Long projectId, FormatRapport format);
}
