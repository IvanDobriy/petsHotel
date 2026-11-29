package ru.otus.ai.danilchenko.report.excel;

import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.report.dto.OccupancyReportResponse;

@Component
public class OccupancyExcelWriter extends AbstractExcelWriter implements ExcelReportWriter<OccupancyReportResponse> {
    @Override
    public byte[] write(OccupancyReportResponse report) {
        return writeWorkbook(wb -> {
            var sheet = sheet(wb, "Occupancy", "Occupancy", "From", "To", "Total rooms",
                    "Total room-nights", "Booked room-nights", "Occupancy %");
            var dates = dateStyle(wb);
            var row = sheet.createRow(3);
            style(cell(row, 0, report.from()), dates);
            style(cell(row, 1, report.to()), dates);
            cell(row, 2, report.totalRooms());
            cell(row, 3, report.totalRoomNights());
            cell(row, 4, report.bookedRoomNights());
            style(cell(row, 5, report.occupancyPercent()), percentStyle(wb));
            autoSize(sheet, 6);
        });
    }
}
