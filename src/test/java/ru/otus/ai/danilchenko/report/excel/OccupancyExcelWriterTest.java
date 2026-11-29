package ru.otus.ai.danilchenko.report.excel;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.poi.ss.usermodel.CellType;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.report.dto.OccupancyReportResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.otus.ai.danilchenko.report.excel.ExcelWriterAssertions.*;

class OccupancyExcelWriterTest {
    @Test
    void writesDatesAndNumericPercentage() throws Exception {
        var from = LocalDate.of(2026, 1, 1);
        var report = new OccupancyReportResponse(from, from.plusDays(2), 1, 2, 1, new BigDecimal("50.00"));
        try (var workbook = open(new OccupancyExcelWriter().write(report))) {
            var sheet = workbook.getSheet("Occupancy");
            layout(sheet, "Occupancy", "From", "To", "Total rooms", "Total room-nights", "Booked room-nights", "Occupancy %");
            assertThat(sheet.getRow(3).getCell(0).getLocalDateTimeCellValue().toLocalDate()).isEqualTo(from);
            assertThat(sheet.getRow(3).getCell(0).getCellStyle().getDataFormatString()).isEqualTo("yyyy-mm-dd");
            var percentage = sheet.getRow(3).getCell(5);
            assertThat(percentage.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(percentage.getNumericCellValue()).isEqualTo(50);
            assertThat(percentage.getCellStyle().getDataFormatString()).isEqualTo("0.00");
        }
    }
}
