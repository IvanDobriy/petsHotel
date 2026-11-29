package ru.otus.ai.danilchenko.pet.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import ru.otus.ai.danilchenko.pet.PetSpecies;

public record PetRequest(
        @Positive Long ownerId,
        @Size(max = 255) String ownerName,
        @Pattern(regexp = "[+]?[0-9]{7,19}") String ownerPhone,
        @NotBlank @Size(max = 255) String name,
        @NotNull PetSpecies species,
        @Size(max = 255) String breed,
        @PastOrPresent LocalDate birthDate,
        String notes
) {
}
