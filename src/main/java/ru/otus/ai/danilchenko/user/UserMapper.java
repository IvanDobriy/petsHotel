package ru.otus.ai.danilchenko.user;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.otus.ai.danilchenko.user.dto.UserRequest;
import ru.otus.ai.danilchenko.user.dto.UserResponse;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserResponse toResponse(User user);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toUser(UserRequest request, Long id);
}
