package ru.otus.ai.danilchenko.booking;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.otus.ai.danilchenko.booking.dto.BookingRequest;
import ru.otus.ai.danilchenko.booking.dto.BookingResponse;

@Mapper(componentModel = "spring")
public interface BookingMapper {
    BookingResponse toResponse(Booking entity);

    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "totalPrice", ignore = true)
    Booking toEntity(BookingRequest request, Long id);
}
