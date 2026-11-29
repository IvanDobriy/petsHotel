package ru.otus.ai.danilchenko.room;

import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    Optional<Room> findById(long id);

    List<Room> findAll(int limit, long offset);

    long count();

    boolean deleteById(long id);

    boolean existsById(long id);

    List<Room> findActiveByType(RoomType type, int limit, long offset);

    long countActive(RoomType type);

    Optional<Room> findActiveById(long id);

    Optional<Room> lockById(long id);

    boolean updateActive(long id, boolean active);

    Room save(Room entity);
}
