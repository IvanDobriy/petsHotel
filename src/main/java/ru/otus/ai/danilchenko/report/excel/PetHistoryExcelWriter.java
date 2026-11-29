package ru.otus.ai.danilchenko.report.excel;

import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.report.dto.PetHistoryReportResponse;

@Component
public class PetHistoryExcelWriter extends AbstractExcelWriter implements ExcelReportWriter<PetHistoryReportResponse> {
    @Override
    public byte[] write(PetHistoryReportResponse report) {
        return writeWorkbook(wb -> {
            var summary = sheet(wb, "PetHistory", "Pet history", "Pet ID", "Pet name", "From", "To", "Total spent");
            var dates = dateStyle(wb);
            var money = moneyStyle(wb);
            var row = summary.createRow(3);
            cell(row, 0, report.petId());
            cell(row, 1, report.petName());
            style(cell(row, 2, report.from()), dates);
            style(cell(row, 3, report.to()), dates);
            style(cell(row, 4, report.totalSpent()), money);
            autoSize(summary, 5);

            var detail = sheet(wb, "PetHistory Bookings", "Pet history bookings", "Booking ID",
                    "Room code", "Check-in", "Check-out", "Status", "Total price");
            int index = 3;
            for (var entry : report.bookings()) {
                var item = detail.createRow(index++);
                cell(item, 0, entry.bookingId());
                cell(item, 1, entry.roomCode());
                style(cell(item, 2, entry.checkIn()), dates);
                style(cell(item, 3, entry.checkOut()), dates);
                cell(item, 4, entry.status());
                style(cell(item, 5, entry.totalPrice()), money);
            }
            autoSize(detail, 6);
        });
    }
}
