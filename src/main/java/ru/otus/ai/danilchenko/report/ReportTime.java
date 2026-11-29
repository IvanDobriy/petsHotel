package ru.otus.ai.danilchenko.report;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

final class ReportTime {
    private ReportTime() {
    }

    static OffsetDateTime postgresBoundary(Instant instant) {
        // PostgreSQL stores microseconds. Ceil both bounds to preserve the half-open interval.
        return instant.plusNanos((1_000 - instant.getNano() % 1_000) % 1_000).atOffset(ZoneOffset.UTC);
    }
}
