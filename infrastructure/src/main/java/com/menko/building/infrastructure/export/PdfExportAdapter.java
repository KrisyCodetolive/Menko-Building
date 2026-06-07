package com.menko.building.infrastructure.export;

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.model.Devis;
import com.menko.building.domain.model.Facture;
import com.menko.building.domain.port.out.PdfExportPort;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class PdfExportAdapter implements PdfExportPort {

    private static final DeviceRgb PRIMARY  = new DeviceRgb(0, 51, 102);
    private static final DeviceRgb TOTAL_BG = new DeviceRgb(215, 228, 242);
    private static final DeviceRgb ROW_ALT  = new DeviceRgb(242, 246, 251);

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Europe/Paris"));

    // ===== Public API =====

    @Override
    public byte[] generateDevisPdf(DevisPdfData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(40, 40, 50, 40);

            Devis devis = data.devis();
            addHeader(doc, bold, regular, "DEVIS", devis.getDevisNumber(), devis.getCreatedAt());
            addClientProjectSection(doc, bold, regular, devis.getClientName(), data.projectName(), data.projectLocation());
            addDescriptionSection(doc, bold, regular, devis.getDescription());
            addMontantSection(doc, bold, regular, devis.getMontantHt(), devis.getTauxTva(), devis.getMontantTtc());
            addFooterLine(doc, regular, "Statut : " + devis.getStatut().name());

            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF devis", e);
        }
    }

    @Override
    public byte[] generateFacturePdf(FacturePdfData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(40, 40, 50, 40);

            Facture facture = data.facture();
            addHeader(doc, bold, regular, "FACTURE", facture.getFactureNumber(), facture.getCreatedAt());
            addClientProjectSection(doc, bold, regular, null, data.projectName(), data.projectLocation());
            addFactureRefSection(doc, bold, regular, data.devisNumber());
            addMontantSection(doc, bold, regular, facture.getMontantHt(), facture.getTauxTva(), facture.getMontantTtc());
            addFooterLine(doc, regular, "Statut paiement : " + facture.getStatutPaiement().name());

            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF facture", e);
        }
    }

    @Override
    public byte[] generateControlePdf(ControlePdfData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);

            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4);
            doc.setMargins(40, 40, 50, 40);

            ControleMateriau controle = data.controle();
            addHeader(doc, bold, regular, "RAPPORT DE CONTRÔLE",
                    "CTL-" + controle.getId(), controle.getCreatedAt());

            Table t = new Table(UnitValue.createPercentArray(new float[]{35, 65}))
                    .setWidth(UnitValue.createPercentValue(100)).setMarginBottom(12f);
            t.addCell(mkLabel("PROJET :", bold)).addCell(mkValue(nvl(data.projectName()), regular));
            t.addCell(mkLabel("CONTRÔLEUR :", bold)).addCell(mkValue(nvl(data.controleurName()), regular));
            t.addCell(mkLabel("TYPE DE MATÉRIAU :", bold)).addCell(mkValue(nvl(controle.getTypeMateriau()), regular));
            t.addCell(mkLabel("DATE :", bold)).addCell(mkValue(formatLocalDate(controle.getDateControle()), regular));
            t.addCell(mkLabel("STATUT :", bold)).addCell(mkValue(
                    controle.getStatut() != null ? controle.getStatut().name() : "—", regular));
            doc.add(t);

            doc.add(new Paragraph("Observations")
                    .setFont(bold).setFontSize(11f).setFontColor(PRIMARY).setMarginTop(4f));
            doc.add(new Paragraph(controle.getObservations() != null && !controle.getObservations().isBlank()
                    ? controle.getObservations() : "Aucune observation")
                    .setFont(regular).setFontSize(10f));

            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF contrôle", e);
        }
    }

    // ===== Rapport methods =====

    @Override
    public byte[] generateRapportAvancement(RapportAvancementData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4.rotate());
            doc.setMargins(40, 40, 50, 40);

            addReportHeader(doc, bold, regular, "RAPPORT D'AVANCEMENT", data.projectName(), data.projectNumber());
            doc.add(new Paragraph("Avancement global : " + data.avancementGlobal() + "%")
                    .setFont(bold).setFontSize(11f).setFontColor(PRIMARY).setMarginBottom(10f));

            float[] cols = {3, 2, 2, 2, 2};
            Table t = new Table(UnitValue.createPercentArray(cols)).setWidth(UnitValue.createPercentValue(100));
            addTableHeader(t, bold, "Phase", "Type", "Début", "Fin prévue", "Avancement");
            boolean alt = false;
            for (PhaseRow r : data.phases()) {
                addTableRow(t, regular, alt, r.nom(), r.type(),
                        formatLocalDate(r.dateDebut()), formatLocalDate(r.dateFinPrevue()),
                        r.avancement() + "%");
                alt = !alt;
            }
            doc.add(t);
            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF avancement", e);
        }
    }

    @Override
    public byte[] generateRapportMateriaux(RapportMateriauxData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4.rotate());
            doc.setMargins(40, 40, 50, 40);

            addReportHeader(doc, bold, regular, "RAPPORT MATÉRIAUX", data.projectName(), data.projectNumber());

            float[] cols = {2, 4, 2, 2, 2, 1};
            Table t = new Table(UnitValue.createPercentArray(cols)).setWidth(UnitValue.createPercentValue(100));
            addTableHeader(t, bold, "Référence", "Description", "Déclarée", "Utilisée", "Restante", "Unité");
            boolean alt = false;
            for (MateriauRow r : data.materiaux()) {
                addTableRow(t, regular, alt, r.reference(), r.description(),
                        r.declaree().toPlainString(), r.utilisee().toPlainString(),
                        r.restante().toPlainString(), r.unite());
                alt = !alt;
            }
            doc.add(t);
            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF matériaux", e);
        }
    }

    @Override
    public byte[] generateRapportLivraisons(RapportLivraisonsData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4.rotate());
            doc.setMargins(40, 40, 50, 40);

            addReportHeader(doc, bold, regular, "RAPPORT LIVRAISONS", data.projectName(), data.projectNumber());

            float[] cols = {2, 3, 2, 2, 2};
            Table t = new Table(UnitValue.createPercentArray(cols)).setWidth(UnitValue.createPercentValue(100));
            addTableHeader(t, bold, "Numéro", "Fournisseur", "Date prévue", "Date réelle", "Statut");
            boolean alt = false;
            for (LivraisonRow r : data.livraisons()) {
                addTableRow(t, regular, alt, r.numero(), r.fournisseur(),
                        formatLocalDate(r.datePrevue()), formatLocalDate(r.dateReelle()), r.statut());
                alt = !alt;
            }
            doc.add(t);
            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF livraisons", e);
        }
    }

    @Override
    public byte[] generateRapportFinancier(RapportFinancierData data) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfFont bold    = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD);
            PdfFont regular = PdfFontFactory.createFont(StandardFonts.HELVETICA);
            PdfDocument pdf = new PdfDocument(new PdfWriter(out));
            Document doc = new Document(pdf, PageSize.A4.rotate());
            doc.setMargins(40, 40, 50, 40);

            addReportHeader(doc, bold, regular, "RAPPORT FINANCIER", data.projectName(), data.projectNumber());
            doc.add(new Paragraph(
                    String.format("Total HT : %s € | Total TTC : %s €",
                            formatMontant(data.totalDevisHt()), formatMontant(data.totalDevisTtc())))
                    .setFont(bold).setFontSize(10f).setFontColor(PRIMARY).setMarginBottom(8f));

            float[] cols = {2, 3, 2, 2, 2, 2};
            Table t = new Table(UnitValue.createPercentArray(cols)).setWidth(UnitValue.createPercentValue(100));
            addTableHeader(t, bold, "N° Devis", "Client", "HT", "TTC", "Statut devis", "Statut paiement");
            boolean alt = false;
            for (FinancierRow r : data.lignes()) {
                addTableRow(t, regular, alt, r.numero(), r.clientNom(),
                        formatMontant(r.montantHt()) + " €",
                        formatMontant(r.montantTtc()) + " €",
                        r.statut(), r.statutPaiement());
                alt = !alt;
            }
            doc.add(t);
            doc.close();
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération PDF financier", e);
        }
    }

    // ===== Section builders =====

    private void addReportHeader(Document doc, PdfFont bold, PdfFont regular,
                                  String reportType, String projectName, String projectNumber) {
        Table header = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .setWidth(UnitValue.createPercentValue(100));
        header.addCell(new Cell().setBackgroundColor(PRIMARY).setBorder(Border.NO_BORDER).setPadding(10f)
                .add(new Paragraph("MENKO BUILDING").setFont(bold).setFontSize(16f).setFontColor(ColorConstants.WHITE))
                .add(new Paragraph("Plateforme de Gestion BTP").setFont(regular).setFontSize(9f).setFontColor(ColorConstants.WHITE)));
        header.addCell(new Cell().setBackgroundColor(PRIMARY).setBorder(Border.NO_BORDER).setPadding(10f)
                .setTextAlignment(TextAlignment.RIGHT)
                .add(new Paragraph(reportType).setFont(bold).setFontSize(12f).setFontColor(ColorConstants.WHITE))
                .add(new Paragraph("Projet : " + nvl(projectNumber) + " — " + nvl(projectName))
                        .setFont(regular).setFontSize(9f).setFontColor(ColorConstants.WHITE)));
        doc.add(header);
        doc.add(new Paragraph("").setMarginBottom(10f));
    }

    private void addTableHeader(Table t, PdfFont bold, String... labels) {
        for (String label : labels) {
            t.addHeaderCell(new Cell()
                    .setBackgroundColor(PRIMARY).setBorder(Border.NO_BORDER).setPadding(6f)
                    .add(new Paragraph(label).setFont(bold).setFontSize(9f).setFontColor(ColorConstants.WHITE)));
        }
    }

    private void addTableRow(Table t, PdfFont regular, boolean alt, String... values) {
        Color bg = alt ? ROW_ALT : ColorConstants.WHITE;
        for (String v : values) {
            t.addCell(new Cell()
                    .setBackgroundColor(bg).setPadding(5f)
                    .add(new Paragraph(nvl(v)).setFont(regular).setFontSize(9f)));
        }
    }

    private void addHeader(Document doc, PdfFont bold, PdfFont regular,
                            String type, String number, Instant createdAt) {
        Table header = new Table(UnitValue.createPercentArray(new float[]{60, 40}))
                .setWidth(UnitValue.createPercentValue(100));

        header.addCell(new Cell()
                .setBackgroundColor(PRIMARY)
                .setBorder(Border.NO_BORDER)
                .setPadding(12f)
                .add(new Paragraph("MENKO BUILDING")
                        .setFont(bold).setFontSize(18f).setFontColor(ColorConstants.WHITE))
                .add(new Paragraph("Plateforme de Gestion BTP")
                        .setFont(regular).setFontSize(9f).setFontColor(ColorConstants.WHITE)));

        header.addCell(new Cell()
                .setBackgroundColor(PRIMARY)
                .setBorder(Border.NO_BORDER)
                .setPadding(12f)
                .setTextAlignment(TextAlignment.RIGHT)
                .add(new Paragraph(type + " N° " + nvl(number))
                        .setFont(bold).setFontSize(14f).setFontColor(ColorConstants.WHITE))
                .add(new Paragraph("Date : " + formatDate(createdAt))
                        .setFont(regular).setFontSize(10f).setFontColor(ColorConstants.WHITE)));

        doc.add(header);
        doc.add(new Paragraph("").setMarginBottom(12f));
    }

    private void addClientProjectSection(Document doc, PdfFont bold, PdfFont regular,
                                          String clientName, String projectName, String projectLocation) {
        Table t = new Table(UnitValue.createPercentArray(new float[]{30, 70}))
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(12f);

        if (clientName != null && !clientName.isBlank()) {
            t.addCell(mkLabel("CLIENT :", bold)).addCell(mkValue(clientName, regular));
        }
        if (projectName != null && !projectName.isBlank()) {
            t.addCell(mkLabel("PROJET :", bold)).addCell(mkValue(projectName, regular));
        }
        if (projectLocation != null && !projectLocation.isBlank()) {
            t.addCell(mkLabel("LOCALISATION :", bold)).addCell(mkValue(projectLocation, regular));
        }
        doc.add(t);
    }

    private void addDescriptionSection(Document doc, PdfFont bold, PdfFont regular, String description) {
        doc.add(new Paragraph("Description des travaux")
                .setFont(bold).setFontSize(11f).setFontColor(PRIMARY).setMarginTop(4f));
        doc.add(new Paragraph(description != null && !description.isBlank() ? description : "—")
                .setFont(regular).setFontSize(10f).setMarginBottom(14f));
    }

    private void addFactureRefSection(Document doc, PdfFont bold, PdfFont regular, String devisNumber) {
        Table t = new Table(UnitValue.createPercentArray(new float[]{30, 70}))
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(12f);
        t.addCell(mkLabel("DEVIS RÉFÉRENCE :", bold)).addCell(mkValue(nvl(devisNumber), regular));
        doc.add(t);
    }

    private void addMontantSection(Document doc, PdfFont bold, PdfFont regular,
                                    BigDecimal ht, BigDecimal tvaRate, BigDecimal ttc) {
        doc.add(new Paragraph("Récapitulatif financier")
                .setFont(bold).setFontSize(11f).setFontColor(PRIMARY).setMarginTop(4f));

        BigDecimal tva = BigDecimal.ZERO;
        if (ht != null && tvaRate != null) {
            tva = ht.multiply(tvaRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }

        String tvaPct = tvaRate != null ? tvaRate.stripTrailingZeros().toPlainString() + "%" : "20%";

        Table t = new Table(UnitValue.createPercentArray(new float[]{70, 30}))
                .setWidth(UnitValue.createPercentValue(100));

        addAmountRow(t, bold, regular, "Montant HT", ht, false);
        addAmountRow(t, bold, regular, "TVA (" + tvaPct + ")", tva, false);
        addAmountRow(t, bold, regular, "MONTANT TTC", ttc, true);

        doc.add(t);
    }

    private void addAmountRow(Table t, PdfFont bold, PdfFont regular,
                               String label, BigDecimal value, boolean highlight) {
        Cell labelCell = new Cell()
                .add(new Paragraph(label).setFont(highlight ? bold : regular).setFontSize(10f))
                .setPadding(5f);
        Cell valueCell = new Cell()
                .add(new Paragraph(formatMontant(value) + " €")
                        .setFont(bold).setFontSize(10f).setTextAlignment(TextAlignment.RIGHT))
                .setPadding(5f);

        if (highlight) {
            labelCell.setBackgroundColor(TOTAL_BG);
            valueCell.setBackgroundColor(TOTAL_BG);
        } else {
            labelCell.setBackgroundColor(ROW_ALT);
            valueCell.setBackgroundColor(ROW_ALT);
        }
        t.addCell(labelCell).addCell(valueCell);
    }

    private void addFooterLine(Document doc, PdfFont regular, String text) {
        doc.add(new Paragraph(text)
                .setFont(regular).setFontSize(9f)
                .setFontColor(new DeviceRgb(100, 100, 100))
                .setMarginTop(20f));
    }

    // ===== Cell helpers =====

    private Cell mkLabel(String text, PdfFont font) {
        return new Cell().setBorder(Border.NO_BORDER).setPaddingBottom(4f)
                .add(new Paragraph(text).setFont(font).setFontSize(10f).setFontColor(PRIMARY));
    }

    private Cell mkValue(String text, PdfFont font) {
        return new Cell().setBorder(Border.NO_BORDER).setPaddingBottom(4f)
                .add(new Paragraph(text).setFont(font).setFontSize(10f));
    }

    // ===== Formatting =====

    private String formatDate(Instant instant) {
        return instant != null ? DATE_FMT.format(instant) : "—";
    }

    private String formatLocalDate(LocalDate date) {
        return date != null ? date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : "—";
    }

    private String formatMontant(BigDecimal value) {
        if (value == null) return "0,00";
        return NumberFormat.getInstance(Locale.FRANCE).format(value);
    }

    private String nvl(String s) {
        return s != null ? s : "";
    }
}
