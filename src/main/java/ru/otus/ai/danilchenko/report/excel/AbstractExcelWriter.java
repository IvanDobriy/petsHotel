package ru.otus.ai.danilchenko.report.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.function.Consumer;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Общая разметка отчётов Excel. */
public abstract class AbstractExcelWriter {
    protected XSSFWorkbook newWorkbook() {
        return new XSSFWorkbook();
    }

    protected byte[] writeWorkbook(Consumer<Workbook> populate) {
        try (var workbook = newWorkbook(); var output = new ByteArrayOutputStream()) {
            populate.accept(workbook);
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate XLSX report", ex);
        }
    }

    protected CellStyle headerStyle(Workbook wb) {
        var style = boldStyle(wb);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setWrapText(true);
        return style;
    }

    protected CellStyle boldStyle(Workbook wb) {
        var font = wb.createFont();
        font.setBold(true);
        var style = wb.createCellStyle();
        style.setFont(font);
        return style;
    }

    protected CellStyle moneyStyle(Workbook wb) {
        return numberStyle(wb, "#,##0.00");
    }

    protected CellStyle percentStyle(Workbook wb) {
        return numberStyle(wb, "0.00");
    }

    protected CellStyle dateStyle(Workbook wb) {
        return numberStyle(wb, "yyyy-mm-dd");
    }

    private CellStyle numberStyle(Workbook wb, String format) {
        var style = wb.createCellStyle();
        style.setDataFormat(wb.createDataFormat().getFormat(format));
        return style;
    }

    protected void writeTitle(Sheet sheet, String title, int columns) {
        var workbook = sheet.getWorkbook();
        var font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        var style = workbook.createCellStyle();
        style.setFont(font);
        style(cell(sheet.createRow(0), 0, title), style);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, columns - 1));
    }

    protected void writeHeader(Sheet sheet, int rowIdx, String... headers) {
        var row = sheet.createRow(rowIdx);
        var style = headerStyle(sheet.getWorkbook());
        for (int col = 0; col < headers.length; col++) {
            style(cell(row, col, headers[col]), style);
        }
    }

    protected Sheet sheet(Workbook wb, String name, String title, String... headers) {
        var sheet = wb.createSheet(name);
        writeTitle(sheet, title, headers.length);
        writeHeader(sheet, 2, headers);
        sheet.createFreezePane(0, 3);
        return sheet;
    }

    protected void autoSize(Sheet sheet, int columns) {
        for (int col = 0; col < columns; col++) {
            sheet.autoSizeColumn(col);
            sheet.setColumnWidth(col, Math.min(sheet.getColumnWidth(col) + 512, 255 * 256));
        }
    }

    protected Cell cell(Row row, int column, Object value) {
        var cell = row.createCell(column);
        switch (value) {
            case Number number -> cell.setCellValue(number.doubleValue());
            case LocalDate date -> cell.setCellValue(date);
            default -> cell.setCellValue(value.toString());
        }
        return cell;
    }

    protected void style(Cell cell, CellStyle style) {
        cell.setCellStyle(style);
    }
}
