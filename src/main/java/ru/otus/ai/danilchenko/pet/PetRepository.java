package ru.otus.ai.danilchenko.pet;

import java.util.List;
import java.util.Optional;

public interface PetRepository {
    Optional<Pet> findById(long id);

    List<Pet> findAll(int limit, long offset);

    long count();

    boolean deleteById(long id);

    boolean existsById(long id);

    boolean existsByOwnerPhoneAndName(String ownerPhone, String name);

    Optional<Pet> lockById(long id);

    Pet save(Pet entity);
}
