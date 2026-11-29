package ru.otus.ai.danilchenko.report.excel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.report.dto.PetHistoryReportResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.otus.ai.danilchenko.report.excel.ExcelWriterAssertions.*;

class PetHistoryExcelWriterTest {
    @Test
    void writesTwoSheetsWithoutBookingRowsForEmptyHistory() throws Exception {
        var from = LocalDate.of(2026, 1, 1);
        var report = new PetHistoryReportResponse(1L, "Mila", from, from.plusDays(1), List.of(), BigDecimal.ZERO);
        try (var workbook = open(new PetHistoryExcelWriter().write(report))) {
            assertThat(workbook.getNumberOfSheets()).isEqualTo(2);
            layout(workbook.getSheet("PetHistory"), "Pet history", "Pet ID", "Pet name", "From", "To", "Total spent");
            var detail = workbook.getSheet("PetHistory Bookings");
            layout(detail, "Pet history bookings", "Booking ID", "Room code", "Check-in", "Check-out", "Status", "Total price");
            assertThat(detail.getPhysicalNumberOfRows()).isEqualTo(2);
        }
    }
}
