package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.report.dto.BookingShort;
import ru.otus.ai.danilchenko.report.dto.RoomTypeRevenue;
import ru.otus.ai.danilchenko.room.RoomType;

public interface ReportRepository {
    RoomTotals roomTotals();

    int bookedNights(ReportPeriod period);

    List<RoomTypeRevenue> revenue(ReportPeriod period);

    List<RoomUsage> utilization(ReportPeriod period, int limit, long offset);

    long activeRoomCount();

    Map<BookingStatus, Integer> statusSummary(ReportPeriod period);

    List<BookingShort> petHistory(long petId, ReportPeriod period);

    record RoomTotals(int rooms, long capacity) {
    }

    record RoomUsage(long roomId, String code, RoomType type, int bookingsCount,
                     int bookedNights, BigDecimal revenue) {
    }
}
