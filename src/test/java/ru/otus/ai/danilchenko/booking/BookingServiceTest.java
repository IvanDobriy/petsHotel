package ru.otus.ai.danilchenko.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import ru.otus.ai.danilchenko.booking.dto.BookingRequest;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.pet.Pet;
import ru.otus.ai.danilchenko.pet.PetRepository;
import ru.otus.ai.danilchenko.pet.PetSpecies;
import ru.otus.ai.danilchenko.room.Room;
import ru.otus.ai.danilchenko.room.RoomRepository;
import ru.otus.ai.danilchenko.room.RoomType;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingServiceTest {
    private final BookingRepository bookings = mock(BookingRepository.class);
    private final PetRepository pets = mock(PetRepository.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final BookingService service = new BookingService(bookings, Mappers.getMapper(BookingMapper.class), pets, rooms, mock(BookingStatusHistoryRepository.class));
    private final LocalDate from = LocalDate.now().plusDays(1);
    private final LocalDate to = from.plusDays(3);
    private final BigDecimal dailyPrice = new BigDecimal("125.50");

    @BeforeEach
    void setUp() {
        when(bookings.save(any())).thenAnswer(call -> {
            Booking b = call.getArgument(0);
            return b.id() != null ? b : new Booking(100L, b.petId(), b.roomId(), b.checkIn(), b.checkOut(),
                    b.status(), b.totalPrice(), b.createdAt(), b.updatedAt());
        });
    }

    @Test
    void createsBookingWithPriceForTheNumberOfNights() {
        availableRoom();
        var booking = service.create(new BookingRequest(1L, 2L, from, to));
        assertThat(booking.status()).isEqualTo(BookingStatus.CREATED);
        assertThat(booking.totalPrice()).isEqualByComparingTo("376.50");
    }

    @Test
    void rejectsOverlappingBooking() {
        availableRoom();
        when(bookings.countOverlapping(2, from, to)).thenReturn(1L);
        assertThatThrownBy(() -> service.create(new BookingRequest(1L, 2L, from, to)))
                .isInstanceOf(ConflictException.class).hasMessage("Room is already booked for these dates");
        verify(bookings, never()).save(any());
    }

    @Test
    void validatesStatusTransitions() {
        when(bookings.lockById(3))
                .thenReturn(Optional.of(booking(BookingStatus.CREATED)))
                .thenReturn(Optional.of(booking(BookingStatus.CREATED)))
                .thenReturn(Optional.of(booking(BookingStatus.CONFIRMED)))
                .thenReturn(Optional.of(booking(BookingStatus.CHECKED_IN)))
                .thenReturn(Optional.of(booking(BookingStatus.CHECKED_OUT)));
        assertThatThrownBy(() -> service.checkIn(3)).isInstanceOf(ConflictException.class);
        assertThat(service.confirm(3).status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(service.checkIn(3).status()).isEqualTo(BookingStatus.CHECKED_IN);
        assertThat(service.checkOut(3).status()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThatThrownBy(() -> service.cancel(3, null)).isInstanceOf(ConflictException.class);
    }

    private Booking booking(BookingStatus status) {
        return new Booking(3L, 1L, 2L, from, to, status, dailyPrice, null, null);
    }

    private void availableRoom() {
        when(pets.lockById(1)).thenReturn(Optional.of(
                new Pet(1L, null, "Owner", "+70000000001", "Pet", PetSpecies.CAT, null, null, null, null, null)));
        when(rooms.lockById(2)).thenReturn(Optional.of(new Room(2L, "T-1", RoomType.STANDARD, 1, dailyPrice, true, null, null)));
    }
}
