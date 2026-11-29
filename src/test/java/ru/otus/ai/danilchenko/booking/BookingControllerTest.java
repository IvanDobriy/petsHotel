package ru.otus.ai.danilchenko.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.ai.danilchenko.booking.dto.BookingResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(BookingController.class)
class BookingControllerTest {
    @Autowired MockMvc mvc;
    @MockBean BookingService service;

    @Test
    void returnsCreatedAndLocation() throws Exception {
        var from = LocalDate.now().plusDays(1);
        var to = from.plusDays(2);
        when(service.create(any())).thenReturn(
                new BookingResponse(3L, 1L, 2L, from, to, BookingStatus.CREATED, BigDecimal.TEN, null, null));
        mvc.perform(post("/api/v1/bookings").contentType(MediaType.APPLICATION_JSON).content("""
                {"petId":1,"roomId":2,"checkIn":"%s","checkOut":"%s"}
                """.formatted(from, to)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/bookings/3"));
    }

    @Test
    void returnsConflictAndNotFound() throws Exception {
        when(service.confirm(3)).thenThrow(new ConflictException("Invalid transition"));
        when(service.getById(4)).thenThrow(new NotFoundException("Booking not found"));
        mvc.perform(post("/api/v1/bookings/3/confirm")).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/bookings/4")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/bookings/invalid")).andExpect(status().isBadRequest());
    }
}
