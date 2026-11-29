package ru.otus.ai.danilchenko.owner;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;

@RestController
@RequestMapping("/api/v1/owners")
@Tag(name = "Owners")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class OwnerController {
    private final OwnerService service;
    private final OwnerRepository owners;

    @PostMapping
    @Operation(summary = "Register an owner, login and wallet")
    public ResponseEntity<Owner> create(@Valid @RequestBody CreateOwner request) {
        var owner = service.create(request.name(), request.phone(), request.email(), request.password(), request.currency());
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(owner.id()).toUri();
        return ResponseEntity.created(location).body(owner);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an owner")
    public Owner get(@PathVariable long id) {
        return owners.find(id).orElseThrow(() -> new NotFoundException("Owner not found"));
    }

    public record CreateOwner(@NotBlank @Size(max = 255) String name,
                              @NotBlank @Pattern(regexp = "[+]?[0-9]{7,19}") String phone,
                              @NotBlank @Email @Size(max = 254) String email,
                              @NotBlank @Size(min = 12, max = 72) String password,
                              @Pattern(regexp = "[A-Z]{3}") String currency) {
    }
}
