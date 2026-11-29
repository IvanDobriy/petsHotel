package ru.otus.ai.danilchenko.report.excel;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.report.dto.BookingTimelineReport;

@Component
public class BookingTimelineExcelWriter extends AbstractExcelWriter
        implements ExcelReportWriter<BookingTimelineReport> {

    @Override
    public byte[] write(BookingTimelineReport report) {
        return writeWorkbook(wb -> {
            summary(wb, report);
            timeline(wb, report);
        });
    }

    private void summary(Workbook wb, BookingTimelineReport report) {
        var sheet = sheet(wb, "Summary", "Booking and payment summary", "Field", "Value", "", "", "");
        var booking = report.booking();
        var money = moneyStyle(wb);
        var date = dateStyle(wb);
        details(sheet.createRow(3), "Booking ID", Long.toString(booking.bookingId()));
        details(sheet.createRow(4), "Pet", booking.petName() + " (#" + booking.petId() + ")");
        details(sheet.createRow(5), "Room", booking.roomCode() + " (#" + booking.roomId() + ")");
        style(details(sheet.createRow(6), "Check-in", booking.checkIn()), date);
        style(details(sheet.createRow(7), "Check-out", booking.checkOut()), date);
        details(sheet.createRow(8), "Current status", booking.currentStatus());
        style(details(sheet.createRow(9), "Lodging estimate", booking.lodgingPrice()), money);
        details(sheet.createRow(10), "From (UTC, inclusive)", report.from());
        details(sheet.createRow(11), "To (UTC, exclusive)", report.to());
        details(sheet.createRow(12), "Status history", switch (report.statusHistory()) {
            case NO_EVENTS -> "No status events recorded";
            case PARTIAL -> "Starts at the first recorded transition";
            case FROM_CREATION -> "Recorded from creation";
        });

        writeHeader(sheet, 14, "Scope", "Currency", "Paid", "Refunded", "Net");
        int index = 15;
        if (report.lifetimeTotals().isEmpty()) {
            details(sheet.createRow(index), "Service payments", "No payments recorded");
        }
        for (int i = 0; i < report.lifetimeTotals().size(); i++) {
            totals(sheet.createRow(index++), "Period", report.periodTotals().get(i), money);
            totals(sheet.createRow(index++), "Lifetime", report.lifetimeTotals().get(i), money);
        }
        autoSize(sheet, 5);
    }

    private org.apache.poi.ss.usermodel.Cell details(Row row, String label, Object value) {
        cell(row, 0, label);
        return cell(row, 1, value);
    }

    private void totals(Row row, String scope, BookingTimelineReport.CurrencyTotals totals,
                        org.apache.poi.ss.usermodel.CellStyle money) {
        cell(row, 0, scope);
        cell(row, 1, totals.currency());
        style(cell(row, 2, totals.paid()), money);
        style(cell(row, 3, totals.refunded()), money);
        style(cell(row, 4, totals.net()), money);
    }

    private void timeline(Workbook wb, BookingTimelineReport report) {
        var headers = new String[]{"Time (UTC)", "Event", "Source ID", "Actor role", "Actor ID",
                "Previous status", "New status", "Reason", "Wallet owner ID", "Pet ID", "Service ID",
                "Service at purchase", "Amount", "Currency", "Original payment ID"};
        var sheet = sheet(wb, "Timeline", "Booking and payment timeline", headers);
        var money = moneyStyle(wb);
        int index = 3;
        for (var event : report.events()) {
            var row = sheet.createRow(index++);
            var values = new Object[]{event.timestamp(), event.type(), Long.toString(event.sourceId()),
                    event.actorRole(), event.actorId(), event.previousStatus(), event.newStatus(), event.reason(),
                    id(event.ownerId()), id(event.petId()), id(event.serviceId()), event.serviceName(),
                    event.amount(), event.currency(), id(event.paymentId())};
            for (int column = 0; column < values.length; column++) {
                if (values[column] != null) {
                    cell(row, column, values[column]);
                }
            }
            if (event.amount() != null) {
                style(row.getCell(12), money);
            }
        }
        autoSize(sheet, headers.length);
    }

    private String id(Long value) {
        return value == null ? null : value.toString();
    }
}
