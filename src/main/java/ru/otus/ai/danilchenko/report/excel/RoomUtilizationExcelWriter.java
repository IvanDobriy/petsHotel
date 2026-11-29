package ru.otus.ai.danilchenko.report.excel;

import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.report.dto.RoomUtilizationResponse;

@Component
public class RoomUtilizationExcelWriter extends AbstractExcelWriter
        implements ExcelReportWriter<PageResponse<RoomUtilizationResponse>> {
    @Override
    public byte[] write(PageResponse<RoomUtilizationResponse> report) {
        return writeWorkbook(wb -> {
            var sheet = sheet(wb, "RoomUtilization", "Room utilization", "Room ID", "Code", "Type",
                    "Bookings count", "Booked nights", "Revenue", "Utilization %");
            var money = moneyStyle(wb);
            var percent = percentStyle(wb);
            int index = 3;
            for (var entry : report.content()) {
                var row = sheet.createRow(index++);
                cell(row, 0, entry.roomId());
                cell(row, 1, entry.code());
                cell(row, 2, entry.type());
                cell(row, 3, entry.bookingsCount());
                cell(row, 4, entry.bookedNights());
                style(cell(row, 5, entry.revenue()), money);
                style(cell(row, 6, entry.utilizationPercent()), percent);
            }
            autoSize(sheet, 7);
        });
    }
}
