package ru.otus.ai.danilchenko.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.auth.Access;
import ru.otus.ai.danilchenko.booking.dto.BookingRequest;
import ru.otus.ai.danilchenko.booking.dto.BookingResponse;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.pet.PetRepository;
import ru.otus.ai.danilchenko.room.Room;
import ru.otus.ai.danilchenko.room.RoomRepository;

@Service
@Transactional
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository repository;
    private final BookingMapper mapper;
    private final PetRepository pets;
    private final RoomRepository rooms;
    private final BookingStatusHistoryRepository history;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse create(BookingRequest request) {
        validateDates(request.checkIn(), request.checkOut());

        // Блокируем строки перед проверками, чтобы параллельные брони одной комнаты выполнялись последовательно.
        pets.lockById(request.petId()).orElseThrow(() -> new NotFoundException("Pet not found"));
        Room room = rooms.lockById(request.roomId()).filter(Room::active)
                .orElseThrow(() -> new NotFoundException("Room not found"));

        if (repository.countOverlapping(room.id(), request.checkIn(), request.checkOut()) != 0) {
            throw new ConflictException("Room is already booked for these dates");
        }

        long nights = ChronoUnit.DAYS.between(request.checkIn(), request.checkOut());
        BigDecimal price = room.dailyPrice().multiply(BigDecimal.valueOf(nights));
        if (price.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new ValidationException("checkOut", "Booking exceeds the maximum total price");
        }
        Booking booking = mapper.toEntity(request, null);
        var saved = repository.save(withStatus(booking, BookingStatus.CREATED, price));
        history.append(saved.id(), null, saved.status(), Access.actorOrSystem(), null);
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(long id) {
        return mapper.toResponse(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<BookingResponse> list(int page, int size) {
        var content = repository.findAll(size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.count());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<BookingResponse> listByPet(long petId, int page, int size) {
        var content = repository.findByPetId(petId, size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.countByPetId(petId));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<BookingResponse> listByRoom(long roomId, int page, int size) {
        var content = repository.findByRoomId(roomId, size, (long) page * size).stream().map(mapper::toResponse).toList();
        return new PageResponse<>(content, page, size, repository.countByRoomId(roomId));
    }

    @Transactional(readOnly = true)
    public boolean hasActiveByPet(long petId) {
        return repository.hasActiveByPet(petId);
    }

    public BookingResponse confirm(long id) {
        return transition(id, BookingStatus.CONFIRMED, null);
    }

    public BookingResponse checkIn(long id) {
        return transition(id, BookingStatus.CHECKED_IN, null);
    }

    public BookingResponse checkOut(long id) {
        return transition(id, BookingStatus.CHECKED_OUT, null);
    }

    public BookingResponse cancel(long id, String reason) {
        return transition(id, BookingStatus.CANCELLED, reason);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<BookingStatusEvent> statusHistory(long id) {
        var booking = repository.findById(id).orElseThrow(() -> notFound(id));
        var pet = pets.findById(booking.petId()).orElseThrow(() -> new NotFoundException("Pet not found"));
        Access.ownerOrStaff(pet.ownerId());
        return history.find(id);
    }

    private BookingResponse transition(long id, BookingStatus target, String reason) {
        Booking booking = repository.lockById(id).orElseThrow(() -> notFound(id));
        boolean allowed = switch (booking.status()) {
            case CREATED -> target == BookingStatus.CONFIRMED || target == BookingStatus.CANCELLED;
            case CONFIRMED -> target == BookingStatus.CHECKED_IN || target == BookingStatus.CANCELLED;
            case CHECKED_IN -> target == BookingStatus.CHECKED_OUT;
            case CHECKED_OUT, CANCELLED -> false;
        };
        if (!allowed) {
            throw new ConflictException("Cannot transition from %s to %s".formatted(booking.status(), target));
        }
        var updated = repository.save(withStatus(booking, target, booking.totalPrice()));
        history.append(id, booking.status(), target, Access.actorOrSystem(), reason);
        return mapper.toResponse(updated);
    }

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkIn.isBefore(LocalDate.now())) {
            throw new ValidationException("checkIn", "must be today or in the future");
        }
        if (checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new ValidationException("checkOut", "must be after 'checkIn'");
        }
    }

    private Booking withStatus(Booking booking, BookingStatus status, BigDecimal price) {
        return new Booking(booking.id(), booking.petId(), booking.roomId(), booking.checkIn(), booking.checkOut(),
                status, price, booking.createdAt(), booking.updatedAt());
    }

    private NotFoundException notFound(long id) {
        return new NotFoundException("Booking %d not found".formatted(id));
    }
}
