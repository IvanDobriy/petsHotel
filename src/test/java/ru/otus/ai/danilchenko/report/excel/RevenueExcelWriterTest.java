package ru.otus.ai.danilchenko.report.excel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.report.dto.RevenueReportResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.otus.ai.danilchenko.report.excel.ExcelWriterAssertions.*;

class RevenueExcelWriterTest {
    @Test
    void writesTwoSheetsWithoutDetailRowsForEmptyReport() throws Exception {
        var from = LocalDate.of(2026, 1, 1);
        var report = new RevenueReportResponse(from, from.plusDays(1), BigDecimal.ZERO, List.of());
        try (var workbook = open(new RevenueExcelWriter().write(report))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(2);
            var summary = workbook.getSheet("Revenue");
            layout(summary, "Revenue", "From", "To", "Total revenue");
            assertThat(summary.getRow(3).getCell(2).getCellStyle().getDataFormatString()).isEqualTo("#,##0.00");
            var detail = workbook.getSheet("Revenue by type");
            layout(detail, "Revenue by type", "Room type", "Bookings count", "Revenue");
            assertThat(detail.getPhysicalNumberOfRows()).isEqualTo(2);
        }
    }
}
