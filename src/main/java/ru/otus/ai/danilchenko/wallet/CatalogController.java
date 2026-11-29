package ru.otus.ai.danilchenko.wallet;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

@RestController
@RequestMapping("/api/v1/services")
@Tag(name = "Services")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogRepository catalog;

    @GetMapping
    @Operation(summary = "List available services with their current prices")
    public List<HotelService> list() {
        return catalog.active();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a service", security = @SecurityRequirement(name = "bearer"))
    public HotelService create(@Valid @RequestBody ServiceRequest request) {
        return catalog.save(null, request).orElseThrow();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a service", security = @SecurityRequirement(name = "bearer"))
    public HotelService update(@PathVariable long id, @Valid @RequestBody ServiceRequest request) {
        return catalog.save(id, request).orElseThrow(() -> new NotFoundException("Service not found"));
    }

}
