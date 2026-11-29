package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.otus.ai.danilchenko.common.dto.PageResponse;

@RestController
@Tag(name = "Wallets")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class WalletController {
    private static final String BASE = "/api/v1/owners/{ownerId}/wallet";
    private static final String KEY = "Idempotency-Key";
    private static final String KEY_PATTERN = "[A-Za-z0-9._:-]{1,128}";
    private final WalletService service;

    @GetMapping(BASE)
    @Operation(summary = "Read a wallet balance")
    public Wallet balance(@PathVariable long ownerId) {
        return service.balance(ownerId);
    }

    @GetMapping(BASE + "/transactions")
    @Operation(summary = "List wallet transactions")
    public PageResponse<WalletTransaction> history(@PathVariable long ownerId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.history(ownerId, page, size);
    }

    @PostMapping(BASE + "/top-ups")
    @Operation(summary = "Credit an owner wallet as staff")
    public WalletTransaction topUp(@PathVariable long ownerId, @RequestHeader(KEY) @Pattern(regexp = KEY_PATTERN) String key,
                                   @Valid @RequestBody Amount request) {
        return service.topUp(ownerId, request.amount(), key);
    }

    @PostMapping(BASE + "/payments")
    @Operation(summary = "Pay for a pet service from the owner wallet")
    public WalletTransaction pay(@PathVariable long ownerId, @RequestHeader(KEY) @Pattern(regexp = KEY_PATTERN) String key,
                                 @Valid @RequestBody Payment request) {
        return service.pay(ownerId, request.serviceId(), request.petId(), request.bookingId(), key);
    }

    @PostMapping(BASE + "/payments/{paymentId}/refunds")
    @Operation(summary = "Refund an entire remaining payment or a specified amount as staff")
    public WalletTransaction refund(@PathVariable long ownerId, @PathVariable long paymentId,
                                    @RequestHeader(KEY) @Pattern(regexp = KEY_PATTERN) String key,
                                    @Valid @RequestBody(required = false) Refund request) {
        return service.refund(ownerId, paymentId, request == null ? null : request.amount(), key);
    }

    @GetMapping("/api/v1/bookings/{bookingId}/payments")
    @Operation(summary = "List paid services and refunds for a booking")
    public List<WalletTransaction> bookingHistory(@PathVariable long bookingId) {
        return service.bookingHistory(bookingId);
    }

    public record Amount(@NotNull @Positive @Digits(integer = 14, fraction = 2) BigDecimal amount) {
    }

    public record Refund(@Positive @Digits(integer = 14, fraction = 2) BigDecimal amount) {
    }

    public record Payment(@NotNull @Positive Long serviceId, @NotNull @Positive Long petId,
                          @Positive Long bookingId) {
    }
}
