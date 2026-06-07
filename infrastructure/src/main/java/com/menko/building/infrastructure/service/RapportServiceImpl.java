package com.menko.building.infrastructure.service;

import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.port.in.RapportUseCase;
import com.menko.building.domain.port.out.ExcelExportPort;
import com.menko.building.domain.port.out.PdfExportPort;
import com.menko.building.infrastructure.persistence.entity.*;
import com.menko.building.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RapportServiceImpl implements RapportUseCase {

    private final ProjectJpaRepository       projectRepo;
    private final PlanningPhaseJpaRepository planningRepo;
    private final MateriauJpaRepository      materiauRepo;
    private final BonLivraisonJpaRepository  bonLivraisonRepo;
    private final FournisseurJpaRepository   fournisseurRepo;
    private final DevisJpaRepository         devisRepo;
    private final FactureJpaRepository       factureRepo;
    private final PdfExportPort              pdfExportPort;
    private final ExcelExportPort            excelExportPort;

    @Override
    public byte[] genererRapportAvancement(Long projectId, FormatRapport format) {
        ProjectEntity project = getProject(projectId);
        List<PlanningPhaseEntity> phases = planningRepo.findByProjectIdOrderByOrdreAsc(projectId);
        int avancementGlobal = (int) phases.stream()
                .mapToInt(PlanningPhaseEntity::getAvancement).average().orElse(0);

        List<PdfExportPort.PhaseRow> rows = phases.stream()
                .map(p -> new PdfExportPort.PhaseRow(
                        p.getNom(), p.getType(), p.getDateDebut(),
                        p.getDateFinPrevue(), p.getAvancement()))
                .toList();

        PdfExportPort.RapportAvancementData data = new PdfExportPort.RapportAvancementData(
                project.getName(), project.getProjectNumber(), avancementGlobal, rows);

        return switch (format) {
            case PDF  -> pdfExportPort.generateRapportAvancement(data);
            case XLSX -> excelExportPort.exportRapportAvancement(data);
            case CSV  -> buildCsvAvancement(data);
        };
    }

    @Override
    public byte[] genererRapportMateriaux(Long projectId, FormatRapport format) {
        ProjectEntity project = getProject(projectId);
        List<MateriauEntity> materiaux = materiauRepo.findByProjectIdOrderByReferenceAsc(projectId);

        List<PdfExportPort.MateriauRow> rows = materiaux.stream()
                .map(m -> {
                    BigDecimal utilisee = m.getQuantiteDeclaree().subtract(m.getQuantiteRestante());
                    return new PdfExportPort.MateriauRow(
                            m.getReference(), m.getDescription(),
                            m.getQuantiteDeclaree(), utilisee,
                            m.getQuantiteRestante(), m.getUnite());
                })
                .toList();

        PdfExportPort.RapportMateriauxData data = new PdfExportPort.RapportMateriauxData(
                project.getName(), project.getProjectNumber(), rows);

        return switch (format) {
            case PDF  -> pdfExportPort.generateRapportMateriaux(data);
            case XLSX -> excelExportPort.exportRapportMateriaux(data);
            case CSV  -> buildCsvMateriaux(data);
        };
    }

    @Override
    public byte[] genererRapportLivraisons(Long projectId, FormatRapport format) {
        ProjectEntity project = getProject(projectId);
        List<PdfExportPort.LivraisonRow> rows = bonLivraisonRepo
                .findByProjectIdOrderByDateLivraisonPrevueDesc(projectId).stream()
                .map(b -> {
                    String fournisseur = fournisseurRepo.findById(b.getFournisseurId())
                            .map(FournisseurEntity::getNom).orElse("Inconnu");
                    return new PdfExportPort.LivraisonRow(
                            b.getNumero(), fournisseur,
                            b.getDateLivraisonPrevue(), b.getDateLivraisonReelle(),
                            b.getStatut());
                })
                .toList();

        PdfExportPort.RapportLivraisonsData data = new PdfExportPort.RapportLivraisonsData(
                project.getName(), project.getProjectNumber(), rows);

        return switch (format) {
            case PDF  -> pdfExportPort.generateRapportLivraisons(data);
            case XLSX -> excelExportPort.exportRapportLivraisons(data);
            case CSV  -> buildCsvLivraisons(data);
        };
    }

    @Override
    public byte[] genererRapportFinancier(Long projectId, FormatRapport format) {
        ProjectEntity project = getProject(projectId);
        List<DevisEntity> devisList = devisRepo
                .findAllWithFilters(projectId, null,
                        org.springframework.data.domain.PageRequest.of(0, 1000))
                .getContent();

        BigDecimal totalHt  = devisList.stream()
                .map(DevisEntity::getMontantHt)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalTtc = devisList.stream()
                .map(DevisEntity::getMontantTtc)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<PdfExportPort.FinancierRow> rows = devisList.stream()
                .map(d -> {
                    String statutPaiement = factureRepo
                            .findAllWithFilters(null, d.getId(), null,
                                    org.springframework.data.domain.PageRequest.of(0, 1))
                            .getContent().stream()
                            .findFirst()
                            .map(FactureEntity::getStatutPaiement)
                            .orElse("SANS_FACTURE");
                    return new PdfExportPort.FinancierRow(
                            d.getDevisNumber(), d.getClientName(),
                            d.getMontantHt(), d.getMontantTtc(),
                            d.getStatut(), statutPaiement);
                })
                .toList();

        PdfExportPort.RapportFinancierData data = new PdfExportPort.RapportFinancierData(
                project.getName(), project.getProjectNumber(), totalHt, totalTtc, rows);

        return switch (format) {
            case PDF  -> pdfExportPort.generateRapportFinancier(data);
            case XLSX -> excelExportPort.exportRapportFinancier(data);
            case CSV  -> buildCsvFinancier(data);
        };
    }

    // --- CSV helpers ---

    private byte[] buildCsvAvancement(PdfExportPort.RapportAvancementData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Phase,Type,Date début,Date fin prévue,Avancement (%)\n");
        data.phases().forEach(r ->
                sb.append(csv(r.nom())).append(",").append(csv(r.type())).append(",")
                  .append(r.dateDebut()).append(",").append(r.dateFinPrevue()).append(",")
                  .append(r.avancement()).append("\n"));
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] buildCsvMateriaux(PdfExportPort.RapportMateriauxData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Référence,Description,Déclarée,Utilisée,Restante,Unité\n");
        data.materiaux().forEach(r ->
                sb.append(csv(r.reference())).append(",").append(csv(r.description())).append(",")
                  .append(r.declaree()).append(",").append(r.utilisee()).append(",")
                  .append(r.restante()).append(",").append(r.unite()).append("\n"));
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] buildCsvLivraisons(PdfExportPort.RapportLivraisonsData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Numéro,Fournisseur,Date prévue,Date réelle,Statut\n");
        data.livraisons().forEach(r ->
                sb.append(csv(r.numero())).append(",").append(csv(r.fournisseur())).append(",")
                  .append(r.datePrevue()).append(",").append(r.dateReelle()).append(",")
                  .append(r.statut()).append("\n"));
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] buildCsvFinancier(PdfExportPort.RapportFinancierData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("Numéro devis,Client,Montant HT,Montant TTC,Statut devis,Statut paiement\n");
        data.lignes().forEach(r ->
                sb.append(csv(r.numero())).append(",").append(csv(r.clientNom())).append(",")
                  .append(r.montantHt()).append(",").append(r.montantTtc()).append(",")
                  .append(r.statut()).append(",").append(r.statutPaiement()).append("\n"));
        return sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String csv(String value) {
        if (value == null) return "";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private ProjectEntity getProject(Long projectId) {
        return projectRepo.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }
}
