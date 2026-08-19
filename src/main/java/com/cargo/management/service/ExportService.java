package com.cargo.management.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.swing.JTable;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Vector;

public class ExportService {

    private static final DateTimeFormatter FILE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    /**
     * Exports a JTable to an Excel file (XLSX).
     */
    public Path exportTableToExcel(JTable table, String reportName) throws IOException {
        String fileName = sanitizeFileName(reportName) + "_" + LocalDateTime.now().format(FILE_DATE_FORMAT) + ".xlsx";
        Path outputPath = getExportDirectory().resolve(fileName);

        TableModel model = table.getModel();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sanitizeSheetName(reportName));

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);

            // Create header row
            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < model.getColumnCount(); col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(model.getColumnName(col));
                cell.setCellStyle(headerStyle);
            }

            // Create data rows
            for (int row = 0; row < model.getRowCount(); row++) {
                Row excelRow = sheet.createRow(row + 1);
                for (int col = 0; col < model.getColumnCount(); col++) {
                    Object value = model.getValueAt(row, col);
                    Cell cell = excelRow.createCell(col);
                    if (value == null) {
                        cell.setCellValue("");
                    } else if (value instanceof Number) {
                        cell.setCellValue(((Number) value).doubleValue());
                    } else {
                        cell.setCellValue(value.toString());
                    }
                }
            }

            // Auto-size columns
            for (int col = 0; col < model.getColumnCount(); col++) {
                sheet.autoSizeColumn(col);
            }

            try (FileOutputStream fos = new FileOutputStream(outputPath.toFile())) {
                workbook.write(fos);
            }
        }
        return outputPath;
    }

    /**
     * Exports a JTable to a PDF file.
     */
    public Path exportTableToPdf(JTable table, String reportName) throws IOException {
        String fileName = sanitizeFileName(reportName) + "_" + LocalDateTime.now().format(FILE_DATE_FORMAT) + ".pdf";
        Path outputPath = getExportDirectory().resolve(fileName);

        TableModel model = table.getModel();
        int rowCount = model.getRowCount();
        int colCount = model.getColumnCount();

        // Calculate margins and column widths
        float margin = 40;
        float pageWidth = PDRectangle.A4.getWidth();
        float pageHeight = PDRectangle.A4.getHeight();
        float tableWidth = pageWidth - 2 * margin;
        float colWidth = tableWidth / Math.max(colCount, 1);

        float titleHeight = 30;
        float headerHeight = 20;
        float rowHeight = 18;

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            PDPageContentStream contentStream = new PDPageContentStream(document, page);

            // Title
            contentStream.beginText();
            contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
            contentStream.newLineAtOffset(margin, pageHeight - 50);
            contentStream.showText(reportName);
            contentStream.endText();

            contentStream.beginText();
            contentStream.setFont(PDType1Font.HELVETICA, 10);
            contentStream.newLineAtOffset(margin, pageHeight - 65);
            contentStream.showText("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            contentStream.endText();

            // Header
            float y = pageHeight - margin - titleHeight;
            contentStream.setNonStrokingColor(0.2f, 0.3f, 0.5f);
            contentStream.addRect(margin, y - headerHeight, tableWidth, headerHeight);
            contentStream.fill();

            contentStream.setNonStrokingColor(1, 1, 1);
            contentStream.setFont(PDType1Font.HELVETICA_BOLD, 10);
            for (int col = 0; col < colCount; col++) {
                contentStream.beginText();
                contentStream.newLineAtOffset(margin + col * colWidth + 3, y - headerHeight + 5);
                contentStream.showText(truncate(model.getColumnName(col), colWidth - 6));
                contentStream.endText();
            }

            y -= headerHeight;

            // Data rows
            contentStream.setFont(PDType1Font.HELVETICA, 9);
            for (int row = 0; row < rowCount; row++) {
                if (y < margin + rowHeight) {
                    // New page
                    contentStream.close();
                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    contentStream = new PDPageContentStream(document, page);
                    y = pageHeight - margin - 20;

                    // Redraw header on new page
                    contentStream.setNonStrokingColor(0.2f, 0.3f, 0.5f);
                    contentStream.addRect(margin, y - headerHeight, tableWidth, headerHeight);
                    contentStream.fill();
                    contentStream.setNonStrokingColor(1, 1, 1);
                    contentStream.setFont(PDType1Font.HELVETICA_BOLD, 10);
                    for (int col = 0; col < colCount; col++) {
                        contentStream.beginText();
                        contentStream.newLineAtOffset(margin + col * colWidth + 3, y - headerHeight + 5);
                        contentStream.showText(truncate(model.getColumnName(col), colWidth - 6));
                        contentStream.endText();
                    }
                    y -= headerHeight;
                }

                contentStream.setNonStrokingColor(0, 0, 0);
                if (row % 2 == 1) {
                    contentStream.setNonStrokingColor(0.95f, 0.95f, 0.95f);
                    contentStream.addRect(margin, y - rowHeight, tableWidth, rowHeight);
                    contentStream.fill();
                    contentStream.setNonStrokingColor(0, 0, 0);
                }

                for (int col = 0; col < colCount; col++) {
                    Object value = model.getValueAt(row, col);
                    String cellText = value == null ? "" : value.toString();
                    contentStream.beginText();
                    contentStream.newLineAtOffset(margin + col * colWidth + 3, y - rowHeight + 5);
                    contentStream.showText(truncate(cellText, colWidth - 6));
                    contentStream.endText();
                }
                y -= rowHeight;
            }

            contentStream.close();
            document.save(outputPath.toFile());
        }
        return outputPath;
    }

    /**
     * Exports raw data (headers + rows) to a PDF file.
     */
    public Path exportDataToPdf(String reportName, List<String> headers, List<Object[]> data) throws IOException {
        // Build a temp JTable
        Vector<String> headerVector = new Vector<>(headers);
        Vector<Vector<Object>> dataVector = new Vector<>();
        for (Object[] row : data) {
            dataVector.add(new Vector<>(java.util.Arrays.asList(row)));
        }
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(dataVector, headerVector);
        JTable tempTable = new JTable(model);
        return exportTableToPdf(tempTable, reportName);
    }

    /**
     * Exports raw data (headers + rows) to Excel.
     */
    public Path exportDataToExcel(String reportName, List<String> headers, List<Object[]> data) throws IOException {
        Vector<String> headerVector = new Vector<>(headers);
        Vector<Vector<Object>> dataVector = new Vector<>();
        for (Object[] row : data) {
            dataVector.add(new Vector<>(java.util.Arrays.asList(row)));
        }
        javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel(dataVector, headerVector);
        JTable tempTable = new JTable(model);
        return exportTableToExcel(tempTable, reportName);
    }

    /**
     * Exports a Map of label -> value as a simple PDF report (for analytics).
     */
    public Path exportAnalyticsToPdf(String reportName, Map<String, Long> data) throws IOException {
        String fileName = sanitizeFileName(reportName) + "_" + LocalDateTime.now().format(FILE_DATE_FORMAT) + ".pdf";
        Path outputPath = getExportDirectory().resolve(fileName);

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            PDPageContentStream contentStream = new PDPageContentStream(document, page);

            float margin = 40;
            float pageHeight = PDRectangle.A4.getHeight();
            float y = pageHeight - 50;

            contentStream.setFont(PDType1Font.HELVETICA_BOLD, 14);
            contentStream.beginText();
            contentStream.newLineAtOffset(margin, y);
            contentStream.showText(reportName);
            contentStream.endText();

            y -= 30;
            contentStream.setFont(PDType1Font.HELVETICA, 10);

            for (Map.Entry<String, Long> entry : data.entrySet()) {
                contentStream.beginText();
                contentStream.newLineAtOffset(margin, y);
                contentStream.showText(entry.getKey() + ": " + entry.getValue());
                contentStream.endText();
                y -= 20;
            }

            contentStream.close();
            document.save(outputPath.toFile());
        }
        return outputPath;
    }

    private Path getExportDirectory() throws IOException {
        Path exportsDir = Paths.get("exports");
        if (!Files.exists(exportsDir)) {
            Files.createDirectories(exportsDir);
        }
        return exportsDir;
    }

    private String sanitizeFileName(String name) {
        return name.replaceAll("[^a-zA-Z0-9-_]", "_");
    }

    private String sanitizeSheetName(String name) {
        String sanitized = name.replaceAll("[^a-zA-Z0-9-_]", "_");
        return sanitized.length() > 31 ? sanitized.substring(0, 31) : sanitized;
    }

    private String truncate(String text, float maxWidth) {
        if (text == null) return "";
        // Approximate: ~6 chars per inch at 10pt font, colWidth/12 chars max
        int maxChars = Math.max(1, (int) (maxWidth / 12));
        return text.length() > maxChars ? text.substring(0, maxChars) : text;
    }
}