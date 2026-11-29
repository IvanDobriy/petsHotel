package ru.otus.ai.danilchenko.room;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.otus.ai.danilchenko.room.dto.RoomRequest;
import ru.otus.ai.danilchenko.room.dto.RoomResponse;

@Mapper(componentModel = "spring")
public interface RoomMapper {
    RoomResponse toResponse(Room entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "active", source = "active")
    Room toEntity(RoomRequest request, Long id, boolean active);
}
