package ru.otus.ai.danilchenko.booking;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;

public interface BookingRepository {
    Optional<Booking> findById(long id);

    List<Booking> findAll(int limit, long offset);

    long count();

    boolean deleteById(long id);

    boolean existsById(long id);

    List<Booking> findOverlapping(long roomId, LocalDate checkIn, LocalDate checkOut);

    long countOverlapping(long roomId, LocalDate checkIn, LocalDate checkOut);

    Optional<Booking> lockById(long id);

    boolean hasActiveByPet(long petId);

    List<Booking> findByPetId(long petId, int limit, long offset);

    long countByPetId(long petId);

    List<Booking> findByRoomId(long roomId, int limit, long offset);

    long countByRoomId(long roomId);

    Booking save(Booking entity);
}
