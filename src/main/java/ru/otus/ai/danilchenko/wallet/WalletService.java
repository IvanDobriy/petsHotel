package ru.otus.ai.danilchenko.wallet;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.auth.Access;
import ru.otus.ai.danilchenko.auth.Actor;
import ru.otus.ai.danilchenko.booking.BookingRepository;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.pet.PetRepository;
import ru.otus.ai.danilchenko.wallet.WalletRepository.Purchase;
import ru.otus.ai.danilchenko.wallet.WalletTransaction.Kind;

@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class WalletService {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999.99");
    private static final Purchase NO_PURCHASE = new Purchase(null, null, null, null, null);

    private final WalletRepository wallets;
    private final ServiceOrderRepository orders;
    private final CatalogRepository catalog;
    private final PetRepository pets;
    private final BookingRepository bookings;

    @Transactional(readOnly = true)
    public Wallet balance(long owner) {
        Access.ownerOrStaff(owner);
        return requireWallet(owner, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<WalletTransaction> history(long owner, int page, int size) {
        Access.ownerOrStaff(owner);
        requireWallet(owner, false);
        return new PageResponse<>(wallets.history(owner, size, (long) page * size), page, size, wallets.count(owner));
    }

    public WalletTransaction topUp(long owner, BigDecimal amount, String key) {
        Actor actor = Access.staff();
        Wallet wallet = requireWallet(owner, true);
        String signature = "TOP_UP:" + canonical(amount);
        return replay(owner, key, signature).orElseGet(() ->
                append(wallet, Kind.TOP_UP, amount, actor, key, signature, NO_PURCHASE));
    }

    public WalletTransaction pay(long owner, long serviceId, long petId, Long bookingId, String key) {
        Actor actor = Access.owner(owner);
        Wallet wallet = requireWallet(owner, true);
        String signature = "PAYMENT:%s:%s:%s".formatted(serviceId, petId, bookingId);
        var replay = replay(owner, key, signature);
        if (replay.isPresent()) {
            return replay.orElseThrow();
        }

        var pet = pets.lockById(petId).orElseThrow(() -> new NotFoundException("Pet not found"));
        if (!Objects.equals(pet.ownerId(), owner)) {
            throw new AccessDeniedException("Pet is not owned by the payer");
        }
        var service = catalog.lock(serviceId).orElseThrow(() -> new NotFoundException("Service not found"));
        if (!service.active() || !service.currency().equals(wallet.currency())) {
            throw new ConflictException("Service unavailable in this wallet currency");
        }
        if (service.bookingRequired() && bookingId == null) {
            throw new ValidationException("bookingId", "is required for this service");
        }
        if (bookingId != null) {
            var booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found"));
            if (!booking.petId().equals(pet.id())) {
                throw new ValidationException("bookingId", "does not belong to this pet");
            }
        }

        var payment = append(wallet, Kind.PAYMENT, service.price(), actor, key, signature,
                new Purchase(service.id(), service.name(), petId, bookingId, null));
        orders.recordPurchase(payment, actor);
        return payment;
    }

    public WalletTransaction refund(long owner, long paymentId, BigDecimal amount, String key) {
        Actor actor = Access.staff();
        Wallet wallet = requireWallet(owner, true);
        String signature = "REFUND:%d:%s".formatted(paymentId, amount == null ? "remaining" : canonical(amount));
        var replay = replay(owner, key, signature);
        if (replay.isPresent()) {
            return replay.orElseThrow();
        }

        var payment = wallets.payment(owner, paymentId).orElseThrow(() -> new NotFoundException("Payment not found"));
        var remaining = payment.amount().subtract(wallets.refunded(owner, paymentId));
        var refund = amount == null ? remaining : amount;
        if (refund.signum() <= 0 || refund.compareTo(remaining) > 0) {
            throw new ConflictException("Refund exceeds the remaining payment amount");
        }

        return append(wallet, Kind.REFUND, refund, actor, key, signature,
                new Purchase(payment.serviceId(), payment.serviceName(), payment.petId(), payment.bookingId(), payment.id()));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<WalletTransaction> bookingHistory(long bookingId) {
        var booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found"));
        var pet = pets.findById(booking.petId()).orElseThrow(() -> new NotFoundException("Pet not found"));
        Access.ownerOrStaff(pet.ownerId());
        return wallets.bookingHistory(bookingId, Access.actor());
    }

    private Wallet requireWallet(long owner, boolean lock) {
        return wallets.wallet(owner, lock).orElseThrow(() -> new NotFoundException("Wallet not found"));
    }

    private Optional<WalletTransaction> replay(long owner, String key, String signature) {
        return wallets.request(owner, key).map(stored -> {
            if (!stored.signature().equals(signature)) {
                throw new ConflictException("Idempotency key already used with different parameters");
            }
            return stored.transaction();
        });
    }

    private WalletTransaction append(Wallet wallet, Kind kind, BigDecimal amount, Actor actor,
                                     String key, String signature, Purchase purchase) {
        BigDecimal balance = kind == Kind.PAYMENT ? wallet.balance().subtract(amount) : wallet.balance().add(amount);
        if (balance.signum() < 0) {
            throw new ConflictException("Insufficient wallet balance");
        }
        if (balance.compareTo(MAX_BALANCE) > 0) {
            throw new ConflictException("Wallet balance exceeds the supported amount");
        }
        return wallets.append(wallet, kind, amount, balance, actor, key, signature, purchase);
    }

    private String canonical(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
