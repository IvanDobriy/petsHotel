package ru.otus.ai.danilchenko.wallet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.otus.ai.danilchenko.common.dto.PageResponse;

@RestController
@RequestMapping("/api/v1/owners/{ownerId}/service-orders")
@Tag(name = "Service orders")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class ServiceOrderController {
    private final ServiceOrderService orders;

    @GetMapping
    @Operation(summary = "List paid service orders for an owner")
    public PageResponse<ServiceOrder> list(@PathVariable long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.list(ownerId, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Read a paid service order")
    public ServiceOrder get(@PathVariable long ownerId, @PathVariable long id) {
        return orders.get(ownerId, id);
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Accept a paid service as staff")
    public ServiceOrder accept(@PathVariable long ownerId, @PathVariable long id) {
        return orders.accept(ownerId, id);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a paid or accepted service as staff")
    public ServiceOrder cancel(@PathVariable long ownerId, @PathVariable long id,
                               @Valid @RequestBody Cancellation request) {
        return orders.cancel(ownerId, id, request.reason());
    }

    public record Cancellation(@NotBlank @Size(max = 500) String reason) {
    }
}
