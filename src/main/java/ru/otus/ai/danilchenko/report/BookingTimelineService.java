package ru.otus.ai.danilchenko.report;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.auth.Access;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.report.dto.BookingTimelineReport;

@Service
@RequiredArgsConstructor
public class BookingTimelineService {
    private final BookingTimelineRepository repository;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BookingTimelineReport timeline(long bookingId, Instant from, Instant to) {
        if (from == null) {
            throw new ValidationException("from", "is required");
        }
        if (to == null || !to.isAfter(from)) {
            throw new ValidationException("to", "must be after from");
        }
        var booking = repository.booking(bookingId).orElseThrow(() -> new NotFoundException("Booking not found"));
        Access.ownerOrStaff(booking.ownerId());
        var totals = repository.totals(bookingId, from, to);
        return new BookingTimelineReport(booking.details(), from, to, booking.coverage(),
                totals.stream().map(BookingTimelineRepository.CurrencySplit::period).toList(),
                totals.stream().map(BookingTimelineRepository.CurrencySplit::lifetime).toList(),
                repository.events(bookingId, from, to));
    }
}
