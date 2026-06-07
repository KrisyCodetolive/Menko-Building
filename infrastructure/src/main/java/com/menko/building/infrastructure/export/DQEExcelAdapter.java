package com.menko.building.infrastructure.export;

import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.port.out.ExcelExportPort;
import com.menko.building.domain.port.out.ExcelImportPort;
import com.menko.building.domain.port.out.PdfExportPort;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class DQEExcelAdapter implements ExcelExportPort, ExcelImportPort {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Europe/Paris"));

    // ===== Export =====

    @Override
    public byte[] exportDqeToExcel(DQEVersion dqeVersion, String projectName) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("DQE");

            CellStyle titleStyle  = buildTitleStyle(workbook);
            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle numStyle    = buildNumberStyle(workbook);
            CellStyle totalStyle  = buildTotalStyle(workbook);
            CellStyle totalNumStyle = buildTotalNumStyle(workbook);

            // Row 0 — title
            Row r0 = sheet.createRow(0);
            r0.setHeightInPoints(22f);
            Cell titleCell = r0.createCell(0);
            titleCell.setCellValue("DÉTAIL QUANTITATIF ESTIMATIF");
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 5));

            // Row 1 — metadata
            Row r1 = sheet.createRow(1);
            r1.createCell(0).setCellValue("Projet : " + nvl(projectName));
            r1.createCell(2).setCellValue("Version : " + dqeVersion.getVersionNumber());
            r1.createCell(4).setCellValue("Date : " + formatDate(dqeVersion.getCreatedAt()));

            // Row 2 — budget summary
            Row r2 = sheet.createRow(2);
            r2.createCell(4).setCellValue("Budget total :");
            Cell budgetCell = r2.createCell(5);
            budgetCell.setCellValue(toDouble(dqeVersion.getBudgetTotal()));
            budgetCell.setCellStyle(numStyle);

            // Row 3 — separator
            sheet.createRow(3);

            // Row 4 — column headers
            Row r4 = sheet.createRow(4);
            r4.setHeightInPoints(18f);
            String[] cols = {"Référence", "Description", "Qté estimée", "Unité", "Prix unitaire (€)", "Coût total (€)"};
            for (int i = 0; i < cols.length; i++) {
                Cell c = r4.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            // Data rows — sorted by ordre
            List<LigneDQE> lignes = dqeVersion.getLignes() != null ? dqeVersion.getLignes() : List.of();
            lignes = lignes.stream().sorted(Comparator.comparingInt(LigneDQE::getOrdre)).toList();

            int rowIdx = 5;
            for (LigneDQE ligne : lignes) {
                Row r = sheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(nvl(ligne.getReference()));
                r.createCell(1).setCellValue(nvl(ligne.getDescription()));

                Cell qte = r.createCell(2);
                qte.setCellValue(toDouble(ligne.getQuantiteEstimee()));
                qte.setCellStyle(numStyle);

                r.createCell(3).setCellValue(ligne.getUnite() != null ? ligne.getUnite().name() : "");

                Cell pu = r.createCell(4);
                pu.setCellValue(toDouble(ligne.getPrixUnitaire()));
                pu.setCellStyle(numStyle);

                Cell ct = r.createCell(5);
                ct.setCellValue(toDouble(ligne.getCoutTotal()));
                ct.setCellStyle(numStyle);
            }

            // Total row
            Row totalRow = sheet.createRow(rowIdx);
            Cell totalLabel = totalRow.createCell(0);
            totalLabel.setCellValue("BUDGET TOTAL");
            totalLabel.setCellStyle(totalStyle);
            for (int i = 1; i <= 4; i++) {
                Cell filler = totalRow.createCell(i);
                filler.setCellStyle(totalStyle);
            }
            sheet.addMergedRegion(new CellRangeAddress(rowIdx, rowIdx, 0, 4));
            Cell totalValue = totalRow.createCell(5);
            totalValue.setCellValue(toDouble(dqeVersion.getBudgetTotal()));
            totalValue.setCellStyle(totalNumStyle);

            // Column widths
            sheet.setColumnWidth(0, 20 * 256);
            sheet.setColumnWidth(1, 40 * 256);
            sheet.setColumnWidth(2, 15 * 256);
            sheet.setColumnWidth(3, 10 * 256);
            sheet.setColumnWidth(4, 20 * 256);
            sheet.setColumnWidth(5, 20 * 256);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erreur génération Excel DQE", e);
        }
    }

    // ===== Rapport Excel methods =====

    @Override
    public byte[] exportRapportAvancement(PdfExportPort.RapportAvancementData data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Avancement");
            CellStyle headerStyle = buildHeaderStyle(wb);
            addRapportTitle(sheet, wb, "RAPPORT D'AVANCEMENT — " + data.projectName(), 5);
            String[] headers = {"Phase", "Type", "Date début", "Date fin prévue", "Avancement (%)"};
            addHeaders(sheet, wb, headerStyle, 2, headers);
            int rowIdx = 3;
            for (PdfExportPort.PhaseRow r : data.phases()) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nvl(r.nom()));
                row.createCell(1).setCellValue(nvl(r.type()));
                row.createCell(2).setCellValue(r.dateDebut() != null ? r.dateDebut().toString() : "");
                row.createCell(3).setCellValue(r.dateFinPrevue() != null ? r.dateFinPrevue().toString() : "");
                row.createCell(4).setCellValue(r.avancement());
            }
            autoSize(sheet, 5);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) { throw new RuntimeException("Erreur Excel avancement", e); }
    }

    @Override
    public byte[] exportRapportMateriaux(PdfExportPort.RapportMateriauxData data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Matériaux");
            CellStyle headerStyle = buildHeaderStyle(wb);
            CellStyle numStyle = buildNumberStyle(wb);
            addRapportTitle(sheet, wb, "RAPPORT MATÉRIAUX — " + data.projectName(), 6);
            String[] headers = {"Référence", "Description", "Déclarée", "Utilisée", "Restante", "Unité"};
            addHeaders(sheet, wb, headerStyle, 2, headers);
            int rowIdx = 3;
            for (PdfExportPort.MateriauRow r : data.materiaux()) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nvl(r.reference()));
                row.createCell(1).setCellValue(nvl(r.description()));
                createNumCell(row, 2, r.declaree(), numStyle);
                createNumCell(row, 3, r.utilisee(), numStyle);
                createNumCell(row, 4, r.restante(), numStyle);
                row.createCell(5).setCellValue(nvl(r.unite()));
            }
            autoSize(sheet, 6);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) { throw new RuntimeException("Erreur Excel matériaux", e); }
    }

    @Override
    public byte[] exportRapportLivraisons(PdfExportPort.RapportLivraisonsData data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Livraisons");
            CellStyle headerStyle = buildHeaderStyle(wb);
            addRapportTitle(sheet, wb, "RAPPORT LIVRAISONS — " + data.projectName(), 5);
            String[] headers = {"Numéro", "Fournisseur", "Date prévue", "Date réelle", "Statut"};
            addHeaders(sheet, wb, headerStyle, 2, headers);
            int rowIdx = 3;
            for (PdfExportPort.LivraisonRow r : data.livraisons()) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nvl(r.numero()));
                row.createCell(1).setCellValue(nvl(r.fournisseur()));
                row.createCell(2).setCellValue(r.datePrevue() != null ? r.datePrevue().toString() : "");
                row.createCell(3).setCellValue(r.dateReelle() != null ? r.dateReelle().toString() : "");
                row.createCell(4).setCellValue(nvl(r.statut()));
            }
            autoSize(sheet, 5);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) { throw new RuntimeException("Erreur Excel livraisons", e); }
    }

    @Override
    public byte[] exportRapportFinancier(PdfExportPort.RapportFinancierData data) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Financier");
            CellStyle headerStyle = buildHeaderStyle(wb);
            CellStyle numStyle = buildNumberStyle(wb);
            addRapportTitle(sheet, wb, "RAPPORT FINANCIER — " + data.projectName(), 6);
            String[] headers = {"N° Devis", "Client", "HT (€)", "TTC (€)", "Statut devis", "Statut paiement"};
            addHeaders(sheet, wb, headerStyle, 2, headers);
            int rowIdx = 3;
            for (PdfExportPort.FinancierRow r : data.lignes()) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(nvl(r.numero()));
                row.createCell(1).setCellValue(nvl(r.clientNom()));
                createNumCell(row, 2, r.montantHt(), numStyle);
                createNumCell(row, 3, r.montantTtc(), numStyle);
                row.createCell(4).setCellValue(nvl(r.statut()));
                row.createCell(5).setCellValue(nvl(r.statutPaiement()));
            }
            Row totalRow = sheet.createRow(rowIdx);
            totalRow.createCell(0).setCellValue("TOTAL");
            createNumCell(totalRow, 2, data.totalDevisHt(), buildTotalNumStyle(wb));
            createNumCell(totalRow, 3, data.totalDevisTtc(), buildTotalNumStyle(wb));
            autoSize(sheet, 6);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) { throw new RuntimeException("Erreur Excel financier", e); }
    }

    private void addRapportTitle(Sheet sheet, Workbook wb, String title, int nbCols) {
        Row r0 = sheet.createRow(0);
        Cell cell = r0.createCell(0);
        cell.setCellValue(title);
        cell.setCellStyle(buildTitleStyle(wb));
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, nbCols - 1));
        sheet.createRow(1);
    }

    private void addHeaders(Sheet sheet, Workbook wb, CellStyle style, int rowIndex, String... labels) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < labels.length; i++) {
            Cell c = row.createCell(i);
            c.setCellValue(labels[i]);
            c.setCellStyle(style);
        }
    }

    private void createNumCell(Row row, int col, BigDecimal value, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(value != null ? value.doubleValue() : 0.0);
        c.setCellStyle(style);
    }

    private void autoSize(Sheet sheet, int nbCols) {
        for (int i = 0; i < nbCols; i++) sheet.autoSizeColumn(i);
    }

    // ===== Import =====

    @Override
    public List<ImportedLigne> importDqeFromExcel(byte[] excelData) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(excelData))) {
            Sheet sheet = workbook.getSheetAt(0);
            List<ImportedLigne> result = new ArrayList<>();
            int ordre = 1;

            // Data starts at row 5 (0-indexed): rows 0-4 = title/info/budget/separator/headers
            for (int i = 5; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String ref  = getStringValue(row, 0);
                String desc = getStringValue(row, 1);

                if ((ref.isBlank() && desc.isBlank()) || ref.equalsIgnoreCase("BUDGET TOTAL")) continue;

                result.add(new ImportedLigne(
                        ref,
                        desc,
                        getBigDecimalValue(row, 2),
                        getStringValue(row, 3),
                        getBigDecimalValue(row, 4),
                        ordre++
                ));
            }
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Erreur lecture Excel DQE", e);
        }
    }

    // ===== Style builders =====

    private CellStyle buildTitleStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        f.setFontHeightInPoints((short) 14);
        f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setVerticalAlignment(VerticalAlignment.CENTER);
        return s;
    }

    private CellStyle buildHeaderStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        f.setColor(IndexedColors.WHITE.getIndex());
        s.setFont(f);
        s.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        s.setAlignment(HorizontalAlignment.CENTER);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
        return s;
    }

    private CellStyle buildNumberStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        s.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        s.setAlignment(HorizontalAlignment.RIGHT);
        return s;
    }

    private CellStyle buildTotalStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        s.setFont(f);
        s.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    private CellStyle buildTotalNumStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        Font f = wb.createFont();
        f.setBold(true);
        s.setFont(f);
        s.setDataFormat(wb.createDataFormat().getFormat("#,##0.00"));
        s.setAlignment(HorizontalAlignment.RIGHT);
        s.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return s;
    }

    // ===== Cell readers =====

    private String getStringValue(Row row, int col) {
        Cell cell = row.getCell(col);
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default      -> "";
        };
    }

    private BigDecimal getBigDecimalValue(Row row, int col) {
        Cell cell = row.getCell(col);
        if (cell == null) return BigDecimal.ZERO;
        return switch (cell.getCellType()) {
            case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue())
                    .setScale(2, RoundingMode.HALF_UP);
            case STRING  -> {
                try { yield new BigDecimal(cell.getStringCellValue().replace(",", ".")); }
                catch (NumberFormatException e) { yield BigDecimal.ZERO; }
            }
            default -> BigDecimal.ZERO;
        };
    }

    // ===== Utility =====

    private double toDouble(BigDecimal v) {
        return v != null ? v.doubleValue() : 0.0;
    }

    private String nvl(String s) {
        return s != null ? s : "";
    }

    private String formatDate(Instant instant) {
        return instant != null ? DATE_FMT.format(instant) : "";
    }
}
