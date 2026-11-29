package ru.otus.ai.danilchenko.report.excel;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.report.dto.BookingStatusSummaryResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.otus.ai.danilchenko.report.excel.ExcelWriterAssertions.*;

class StatusSummaryExcelWriterTest {
    @Test
    void writesStatusesAndBoldTotal() throws Exception {
        var from = LocalDate.of(2026, 1, 1);
        var report = new BookingStatusSummaryResponse(from, from.plusDays(1), Map.of(), 0);
        try (var workbook = open(new StatusSummaryExcelWriter().write(report))) {
            var sheet = workbook.getSheet("StatusSummary");
            layout(sheet, "Booking status summary", "From", "To", "Status", "Count");
            var total = sheet.getRow(3 + BookingStatus.values().length).getCell(2);
            assertThat(total.getStringCellValue()).isEqualTo("TOTAL");
            assertThat(workbook.getFontAt(total.getCellStyle().getFontIndex()).getBold()).isTrue();
        }
    }
}
