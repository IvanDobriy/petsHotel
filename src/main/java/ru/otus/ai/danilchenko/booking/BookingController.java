package ru.otus.ai.danilchenko.booking;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.booking.dto.BookingRequest;
import ru.otus.ai.danilchenko.booking.dto.BookingResponse;

@RestController
@RequestMapping("/api/v1/bookings")
@Tag(name = "Bookings")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @GetMapping
    @Operation(summary = "List bookings")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public PageResponse<BookingResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a booking")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    public BookingResponse get(@PathVariable long id) {
        return service.getById(id);
    }

    @PostMapping
    @Operation(summary = "Create a booking")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        var response = service.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/by-pet/{petId}")
    @Operation(summary = "List bookings by pet")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public PageResponse<BookingResponse> listByPet(
            @PathVariable long petId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.listByPet(petId, page, size);
    }

    @GetMapping("/by-room/{roomId}")
    @Operation(summary = "List bookings by room")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public PageResponse<BookingResponse> listByRoom(
            @PathVariable long roomId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.listByRoom(roomId, page, size);
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm a booking")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public BookingResponse confirm(@PathVariable long id) {
        return service.confirm(id);
    }

    @PostMapping("/{id}/check-in")
    @Operation(summary = "Check-in a booking")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public BookingResponse checkIn(@PathVariable long id) {
        return service.checkIn(id);
    }

    @PostMapping("/{id}/check-out")
    @Operation(summary = "Check-out a booking")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public BookingResponse checkOut(@PathVariable long id) {
        return service.checkOut(id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a booking")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public BookingResponse cancel(@PathVariable long id, @Valid @RequestBody(required = false) Cancellation body) {
        return service.cancel(id, body == null ? null : body.reason());
    }

    @GetMapping("/{id}/status-history")
    @Operation(summary = "Read the chronological status history")
    public List<BookingStatusEvent> history(@PathVariable long id) {
        return service.statusHistory(id);
    }

    public record Cancellation(@jakarta.validation.constraints.Size(max = 500) String reason) {
    }
}
