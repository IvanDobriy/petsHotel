package ru.otus.ai.danilchenko.pet;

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
import ru.otus.ai.danilchenko.pet.dto.PetRequest;
import ru.otus.ai.danilchenko.pet.dto.PetResponse;

@RestController
@RequestMapping("/api/v1/pets")
@Tag(name = "Pets")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class PetController {
    private final PetService service;

    @GetMapping
    @Operation(summary = "List pets")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public PageResponse<PetResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a pet")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "404", description = "Not found")
    public PetResponse get(@PathVariable long id) {
        return service.getById(id);
    }

    @PostMapping
    @Operation(summary = "Create a pet")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public ResponseEntity<PetResponse> create(@Valid @RequestBody PetRequest request) {
        var response = service.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a pet")
    @ApiResponse(responseCode = "200", description = "Success")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public PetResponse update(@PathVariable long id, @Valid @RequestBody PetRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/owner")
    @Operation(summary = "Link a legacy pet to its verified owner")
    public PetResponse assignOwner(@PathVariable long id, @Valid @RequestBody OwnerAssignment request) {
        return service.assignOwner(id, request.ownerId());
    }

    public record OwnerAssignment(@jakarta.validation.constraints.Positive long ownerId) {
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a pet")
    @ApiResponse(responseCode = "204", description = "No content")
    @ApiResponse(responseCode = "404", description = "Not found")
    @ApiResponse(responseCode = "409", description = "Conflict")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
