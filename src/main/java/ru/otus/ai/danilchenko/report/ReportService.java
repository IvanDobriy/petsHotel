package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.booking.BookingStatus;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.pet.PetRepository;
import ru.otus.ai.danilchenko.report.dto.*;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
@RequiredArgsConstructor
public class ReportService {
    private final ReportRepository repository;
    private final PetRepository pets;

    public OccupancyReportResponse occupancy(ReportPeriod period) {
        validate(period);
        var totals = repository.roomTotals();
        long days = period.days();
        if (totals.capacity() > Integer.MAX_VALUE / days) {
            throw new ValidationException("to", "Period is too large for occupancy totals");
        }
        int totalNights = (int) (totals.capacity() * days);
        int bookedNights = repository.bookedNights(period);
        return new OccupancyReportResponse(period.from(), period.to(), totals.rooms(), totalNights,
                bookedNights, percent(bookedNights, totalNights));
    }

    public RevenueReportResponse revenue(ReportPeriod period) {
        validate(period);
        var rows = repository.revenue(period);
        var total = rows.stream().map(RoomTypeRevenue::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new RevenueReportResponse(period.from(), period.to(), total, rows);
    }

    public PageResponse<RoomUtilizationResponse> utilization(ReportPeriod period, int page, int size) {
        validate(period);
        var content = repository.utilization(period, size, (long) page * size).stream()
                .map(row -> new RoomUtilizationResponse(row.roomId(), row.code(), row.type(), row.bookingsCount(),
                        row.bookedNights(), row.revenue(), percent(row.bookedNights(), period.days())))
                .toList();
        return new PageResponse<>(content, page, size, repository.activeRoomCount());
    }

    public BookingStatusSummaryResponse statusSummary(ReportPeriod period) {
        validate(period);
        var counts = new EnumMap<BookingStatus, Integer>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0);
        }
        counts.putAll(repository.statusSummary(period));
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        return new BookingStatusSummaryResponse(period.from(), period.to(), counts, total);
    }

    public PetHistoryReportResponse petHistory(long petId, ReportPeriod period) {
        validate(period);
        var pet = pets.findById(petId).orElseThrow(() -> new NotFoundException("Pet %d not found".formatted(petId)));
        var rows = repository.petHistory(petId, period);
        var total = rows.stream().map(BookingShort::totalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PetHistoryReportResponse(petId, pet.name(), period.from(), period.to(), rows, total);
    }

    private void validate(ReportPeriod period) {
        if (period == null || period.from() == null || period.to() == null || !period.to().isAfter(period.from())) {
            throw new ValidationException("to", "must be after 'from'");
        }
    }

    private BigDecimal percent(int booked, long total) {
        return total == 0 ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(booked).movePointRight(2)
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }
}
