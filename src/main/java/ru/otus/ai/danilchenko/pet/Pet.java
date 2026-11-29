package ru.otus.ai.danilchenko.pet;

import java.time.Instant;
import java.time.LocalDate;

public record Pet(
        Long id,
        Long ownerId,
        String ownerName,
        String ownerPhone,
        String name,
        PetSpecies species,
        String breed,
        LocalDate birthDate,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
