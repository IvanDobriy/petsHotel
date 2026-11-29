package ru.otus.ai.danilchenko.user;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(long id);

    List<User> findAll(int limit, long offset);

    long count();

    User save(User user);

    boolean deleteById(long id);

    boolean existsByEmail(String email);
}
