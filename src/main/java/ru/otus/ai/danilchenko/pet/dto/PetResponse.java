package ru.otus.ai.danilchenko.pet.dto;

import java.time.Instant;
import java.time.LocalDate;
import ru.otus.ai.danilchenko.pet.PetSpecies;

public record PetResponse(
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
