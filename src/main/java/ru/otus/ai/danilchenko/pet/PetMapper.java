package ru.otus.ai.danilchenko.pet;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.otus.ai.danilchenko.pet.dto.PetRequest;
import ru.otus.ai.danilchenko.pet.dto.PetResponse;

@Mapper(componentModel = "spring")
public interface PetMapper {
    PetResponse toResponse(Pet entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Pet toEntity(PetRequest request, Long id);
}
