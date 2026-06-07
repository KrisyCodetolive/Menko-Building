package com.menko.building.domain.port.out;

import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.model.Facture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PdfExportPort {

    record DevisPdfData(Devis devis, String projectName, String projectLocation) {}

    record FacturePdfData(Facture facture, String devisNumber, String projectName, String projectLocation) {}

    record ControlePdfData(ControleMateriau controle, String projectName, String controleurName) {}

    record PhaseRow(String nom, String type, LocalDate dateDebut, LocalDate dateFinPrevue, int avancement) {}
    record MateriauRow(String reference, String description, BigDecimal declaree, BigDecimal utilisee, BigDecimal restante, String unite) {}
    record LivraisonRow(String numero, String fournisseur, LocalDate datePrevue, LocalDate dateReelle, String statut) {}
    record FinancierRow(String numero, String clientNom, BigDecimal montantHt, BigDecimal montantTtc, String statut, String statutPaiement) {}

    record RapportAvancementData(String projectName, String projectNumber, int avancementGlobal, List<PhaseRow> phases) {}
    record RapportMateriauxData(String projectName, String projectNumber, List<MateriauRow> materiaux) {}
    record RapportLivraisonsData(String projectName, String projectNumber, List<LivraisonRow> livraisons) {}
    record RapportFinancierData(String projectName, String projectNumber, BigDecimal totalDevisHt, BigDecimal totalDevisTtc, List<FinancierRow> lignes) {}

    byte[] generateDevisPdf(DevisPdfData data);

    byte[] generateFacturePdf(FacturePdfData data);

    byte[] generateControlePdf(ControlePdfData data);

    byte[] generateRapportAvancement(RapportAvancementData data);

    byte[] generateRapportMateriaux(RapportMateriauxData data);

    byte[] generateRapportLivraisons(RapportLivraisonsData data);

    byte[] generateRapportFinancier(RapportFinancierData data);
}
