package ru.otus.ai.danilchenko.wallet;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.auth.Access;
import ru.otus.ai.danilchenko.common.dto.PageResponse;
import ru.otus.ai.danilchenko.common.exception.ConflictException;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.wallet.ServiceOrder.Status;

@Service
@RequiredArgsConstructor
public class ServiceOrderService {
    private final ServiceOrderRepository orders;
    private final WalletRepository wallets;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PageResponse<ServiceOrder> list(long owner, int page, int size) {
        Access.ownerOrStaff(owner);
        requireWallet(owner, false);
        return new PageResponse<>(orders.page(owner, size, (long) page * size), page, size, orders.count(owner));
    }

    @Transactional(readOnly = true)
    public ServiceOrder get(long owner, long id) {
        Access.ownerOrStaff(owner);
        return requireOrder(owner, id);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ServiceOrder accept(long owner, long id) {
        return transition(owner, id, Status.ACCEPTED, null);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ServiceOrder cancel(long owner, long id, String reason) {
        return transition(owner, id, Status.CANCELLED, reason.strip());
    }

    private ServiceOrder transition(long owner, long id, Status next, String reason) {
        var actor = Access.staff();
        // Wallet operations and service transitions take the same lock before reading the balance.
        var wallet = requireWallet(owner, true);
        var order = requireOrder(owner, id);
        if (order.status() == Status.CANCELLED || next == Status.ACCEPTED && order.status() != Status.PAID) {
            throw new ConflictException("Invalid service order transition");
        }
        orders.transition(order, next, actor, reason, wallet.balance());
        return requireOrder(owner, id);
    }

    private Wallet requireWallet(long owner, boolean lock) {
        return wallets.wallet(owner, lock).orElseThrow(() -> new NotFoundException("Wallet not found"));
    }

    private ServiceOrder requireOrder(long owner, long id) {
        return orders.find(owner, id).orElseThrow(() -> new NotFoundException("Service order not found"));
    }
}
