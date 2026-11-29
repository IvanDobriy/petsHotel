package ru.otus.ai.danilchenko.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.pet.PetRepository;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportServiceTest {
    private final ReportRepository repository = mock(ReportRepository.class);
    private final ReportService service = new ReportService(repository, mock(PetRepository.class));
    private final LocalDate from = LocalDate.of(2026, 1, 1);
    private final ReportPeriod period = new ReportPeriod(from, from.plusDays(3));

    @Test
    void returnsScaledZeroWithoutRooms() {
        when(repository.roomTotals()).thenReturn(new ReportRepository.RoomTotals(0, 0));
        assertThat(service.occupancy(period).occupancyPercent()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void rejectsInvalidPeriod() {
        assertThatThrownBy(() -> service.occupancy(new ReportPeriod(from, from)))
                .isInstanceOf(ValidationException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsMissingPet() {
        assertThatThrownBy(() -> service.petHistory(99, period)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(repository);
    }
}
