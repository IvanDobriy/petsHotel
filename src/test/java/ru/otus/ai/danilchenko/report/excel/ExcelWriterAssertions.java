package ru.otus.ai.danilchenko.report.excel;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import static org.assertj.core.api.Assertions.assertThat;

final class ExcelWriterAssertions {
    private ExcelWriterAssertions() {
    }

    static XSSFWorkbook open(byte[] bytes) throws IOException {
        assertThat(bytes).isNotEmpty();
        return new XSSFWorkbook(new ByteArrayInputStream(bytes));
    }

    static void layout(Sheet sheet, String title, String... headers) {
        assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo(title);
        assertThat(sheet.getNumMergedRegions()).isEqualTo(1);
        assertThat(sheet.getPaneInformation().getHorizontalSplitPosition()).isEqualTo((short) 3);
        for (int column = 0; column < headers.length; column++) {
            assertThat(sheet.getRow(2).getCell(column).getStringCellValue()).isEqualTo(headers[column]);
        }
    }
}
