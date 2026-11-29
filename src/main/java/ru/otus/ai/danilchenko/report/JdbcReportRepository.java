package ru.otus.ai.danilchenko.report;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.report.dto.BookingShort;
import ru.otus.ai.danilchenko.report.dto.RoomTypeRevenue;
import ru.otus.ai.danilchenko.room.RoomType;

@Repository
@RequiredArgsConstructor
public class JdbcReportRepository implements ReportRepository {
    private final NamedParameterJdbcTemplate jdbc;

    @Override
    public RoomTotals roomTotals() {
        return jdbc.queryForObject(ReportSql.ROOM_TOTALS, Map.of(),
                (rs, row) -> new RoomTotals(rs.getInt("total_rooms"), rs.getLong("total_capacity")));
    }

    @Override
    public int bookedNights(ReportPeriod period) {
        return jdbc.queryForObject(ReportSql.BOOKED_NIGHTS, parameters(period), Integer.class);
    }

    @Override
    public List<RoomTypeRevenue> revenue(ReportPeriod period) {
        return jdbc.query(ReportSql.REVENUE, parameters(period), (rs, row) ->
                new RoomTypeRevenue(RoomType.valueOf(rs.getString("type")),
                        rs.getInt("bookings_count"), rs.getBigDecimal("revenue")));
    }

    @Override
    public List<RoomUsage> utilization(ReportPeriod period, int limit, long offset) {
        var params = parameters(period).addValue("limit", limit).addValue("offset", offset);
        return jdbc.query(ReportSql.UTILIZATION, params, (rs, row) ->
                new RoomUsage(rs.getLong("id"), rs.getString("code"), RoomType.valueOf(rs.getString("type")),
                        rs.getInt("bookings_count"), rs.getInt("booked_nights"), rs.getBigDecimal("revenue")));
    }

    @Override
    public long activeRoomCount() {
        return jdbc.queryForObject(ReportSql.ACTIVE_ROOM_COUNT, Map.of(), Long.class);
    }

    @Override
    public Map<BookingStatus, Integer> statusSummary(ReportPeriod period) {
        Map<BookingStatus, Integer> counts = new EnumMap<>(BookingStatus.class);
        jdbc.query(ReportSql.STATUS_SUMMARY, parameters(period), rs -> {
            counts.put(BookingStatus.valueOf(rs.getString("status")), rs.getInt("cnt"));
        });
        return counts;
    }

    @Override
    public List<BookingShort> petHistory(long petId, ReportPeriod period) {
        return jdbc.query(ReportSql.PET_HISTORY, parameters(period).addValue("petId", petId), (rs, row) ->
                new BookingShort(rs.getLong("id"), rs.getString("code"), rs.getObject("check_in", LocalDate.class),
                        rs.getObject("check_out", LocalDate.class), BookingStatus.valueOf(rs.getString("status")),
                        rs.getBigDecimal("total_price")));
    }

    private MapSqlParameterSource parameters(ReportPeriod period) {
        // Явный тип DATE сохраняет семантику вычитания дат PostgreSQL.
        return new MapSqlParameterSource()
                .addValue("from", period.from(), java.sql.Types.DATE)
                .addValue("to", period.to(), java.sql.Types.DATE);
    }
}
