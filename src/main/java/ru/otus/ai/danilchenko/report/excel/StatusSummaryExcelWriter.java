package ru.otus.ai.danilchenko.report.excel;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.report.dto.BookingStatusSummaryResponse;

@Component
public class StatusSummaryExcelWriter extends AbstractExcelWriter
        implements ExcelReportWriter<BookingStatusSummaryResponse> {
    @Override
    public byte[] write(BookingStatusSummaryResponse report) {
        return writeWorkbook(wb -> {
            var sheet = sheet(wb, "StatusSummary", "Booking status summary", "From", "To", "Status", "Count");
            var dates = dateStyle(wb);
            var total = boldStyle(wb);
            var totalDates = wb.createCellStyle();
            totalDates.cloneStyleFrom(dates);
            totalDates.setFont(wb.getFontAt(total.getFontIndex()));
            int index = 3;
            for (var status : BookingStatus.values()) {
                var row = sheet.createRow(index++);
                writeDates(row, report, dates);
                cell(row, 2, status);
                cell(row, 3, report.countsByStatus().getOrDefault(status, 0));
            }
            var row = sheet.createRow(index);
            writeDates(row, report, totalDates);
            style(cell(row, 2, "TOTAL"), total);
            style(cell(row, 3, report.total()), total);
            autoSize(sheet, 4);
        });
    }

    private void writeDates(Row row, BookingStatusSummaryResponse report, CellStyle dates) {
        style(cell(row, 0, report.from()), dates);
        style(cell(row, 1, report.to()), dates);
    }
}
