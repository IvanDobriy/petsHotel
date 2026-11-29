package ru.otus.ai.danilchenko.report.excel;

import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.report.dto.RevenueReportResponse;

@Component
public class RevenueExcelWriter extends AbstractExcelWriter implements ExcelReportWriter<RevenueReportResponse> {
    @Override
    public byte[] write(RevenueReportResponse report) {
        return writeWorkbook(wb -> {
            var summary = sheet(wb, "Revenue", "Revenue", "From", "To", "Total revenue");
            var dates = dateStyle(wb);
            var money = moneyStyle(wb);
            var row = summary.createRow(3);
            style(cell(row, 0, report.from()), dates);
            style(cell(row, 1, report.to()), dates);
            style(cell(row, 2, report.totalRevenue()), money);
            autoSize(summary, 3);

            var detail = sheet(wb, "Revenue by type", "Revenue by type", "Room type", "Bookings count", "Revenue");
            int index = 3;
            for (var entry : report.byRoomType()) {
                var item = detail.createRow(index++);
                cell(item, 0, entry.type());
                cell(item, 1, entry.bookingsCount());
                style(cell(item, 2, entry.revenue()), money);
            }
            autoSize(detail, 3);
        });
    }
}
