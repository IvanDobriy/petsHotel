package ru.otus.ai.danilchenko.report.excel;

import java.util.Set;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.stereotype.Component;
import ru.otus.ai.danilchenko.report.dto.OwnerWalletReport;

@Component
public class OwnerWalletExcelWriter extends AbstractExcelWriter implements ExcelReportWriter<OwnerWalletReport> {
    @Override
    public byte[] write(OwnerWalletReport report) {
        return writeWorkbook(workbook -> {
            var money = moneyStyle(workbook);
            summary(workbook, money, report.summary());
            services(workbook, money, report);
            timeline(workbook, money, report);
        });
    }

    private void summary(Workbook wb, CellStyle money, OwnerWalletReport.Summary s) {
        var sheet = sheet(wb, "Сводка", "Услуги и кошелёк владельца", "Показатель", "Значение");
        Object[][] rows = {
                {"ID владельца", id(s.ownerId())}, {"Владелец", s.ownerName()}, {"Валюта", s.currency().equals("RUB") ? "Российский рубль (RUB)" : s.currency()},
                {"Начало периода (UTC, включительно)", s.from()}, {"Конец периода (UTC, не включается)", s.to()},
                {"Начальный баланс", s.openingBalance()}, {"Пополнения", s.topUps()}, {"Оплачено", s.paid()},
                {"Возвращено", s.refunded()}, {"Чистые расходы", s.netSpent()}, {"Конечный баланс", s.closingBalance()}
        };
        for (int i = 0; i < rows.length; i++) {
            row(sheet.createRow(3 + i), money, i >= 5 ? Set.of(1) : Set.of(), rows[i]);
        }
        autoSize(sheet, 2);
    }

    private void services(Workbook wb, CellStyle money, OwnerWalletReport report) {
        String[] headers = {"ID оплаты", "ID заказа", "Время оплаты (UTC)", "ID питомца", "Питомец", "ID брони",
                "ID услуги", "Название при покупке", "Оплачено", "Возвращено за период", "Возвращено к концу периода", "Статус на конец периода"};
        var sheet = sheet(wb, "Услуги", "Покупки услуг", headers);
        var moneyColumns = Set.of(8, 9, 10);
        int index = 3;
        for (var service : report.services()) {
            row(sheet.createRow(index++), money, moneyColumns, id(service.paymentId()), id(service.orderId()),
                    service.paidAt(), id(service.petId()), service.petName(), id(service.bookingId()),
                    id(service.serviceId()), service.serviceName(), service.paid(), service.periodRefunded(),
                    service.refundedToEnd(), switch (service.statusAtEnd()) {
                        case "PAID" -> "Оплачена";
                        case "ACCEPTED" -> "Принята в работу";
                        case "CANCELLED" -> "Отменена";
                        default -> "История статусов отсутствует";
                    });
        }
        autoSize(sheet, headers.length);
    }

    private void timeline(Workbook wb, CellStyle money, OwnerWalletReport report) {
        String[] headers = {"Время (UTC)", "Событие", "ID записи", "Роль инициатора", "ID инициатора", "ID заказа", "ID оплаты",
                "ID питомца", "Питомец", "ID брони", "ID услуги", "Услуга", "Изменение баланса", "Баланс", "Причина"};
        var sheet = sheet(wb, "Хронология", "Хронология услуг и кошелька", headers);
        var moneyColumns = Set.of(12, 13);
        int index = 3;
        for (var event : report.events()) {
            row(sheet.createRow(index++), money, moneyColumns, event.timestamp(), switch (event.type()) {
                        case TOP_UP -> "Пополнение";
                        case PAYMENT -> "Оплата услуги";
                        case ACCEPTED -> "Принятие услуги в работу";
                        case CANCELLED -> "Отмена услуги";
                        case REFUND -> "Возврат";
                    }, id(event.sourceId()), switch (event.actorRole()) {
                        case OWNER -> "Владелец";
                        case STAFF -> "Сотрудник";
                        case SYSTEM -> "Система";
                    }, event.actorId(), id(event.orderId()), id(event.paymentId()), id(event.petId()),
                    event.petName(), id(event.bookingId()), id(event.serviceId()), event.serviceName(),
                    event.balanceChange(), event.balanceAfter(), event.reason());
        }
        autoSize(sheet, headers.length);
    }

    private void row(Row row, CellStyle money, Set<Integer> moneyColumns, Object... values) {
        for (int col = 0; col < values.length; col++) {
            if (values[col] != null) {
                var cell = cell(row, col, values[col]);
                if (moneyColumns.contains(col)) {
                    style(cell, money);
                }
            }
        }
    }

    private String id(Long id) {
        return id == null ? null : id.toString();
    }
}
