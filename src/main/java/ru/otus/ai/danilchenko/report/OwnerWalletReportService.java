package ru.otus.ai.danilchenko.report;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.ai.danilchenko.auth.Access;
import ru.otus.ai.danilchenko.common.exception.NotFoundException;
import ru.otus.ai.danilchenko.common.exception.ValidationException;
import ru.otus.ai.danilchenko.report.dto.OwnerWalletReport;

@Service
@RequiredArgsConstructor
public class OwnerWalletReportService {
    private final OwnerWalletReportRepository repository;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public OwnerWalletReport timeline(long owner, Instant from, Instant to) {
        Access.ownerOrStaff(owner);
        if (!to.isAfter(from)) {
            throw new ValidationException("to", "must be after from");
        }
        var summary = repository.summary(owner, from, to).orElseThrow(() -> new NotFoundException("Owner wallet not found"));
        var expected = summary.openingBalance().add(summary.topUps()).subtract(summary.paid()).add(summary.refunded());
        if (expected.compareTo(summary.closingBalance()) != 0) {
            throw new IllegalStateException("Wallet history does not reconcile for owner " + owner);
        }
        return new OwnerWalletReport(summary, repository.purchases(owner, from, to), repository.events(owner, from, to));
    }
}
