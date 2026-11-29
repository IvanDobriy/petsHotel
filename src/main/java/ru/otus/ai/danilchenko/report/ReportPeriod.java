package ru.otus.ai.danilchenko.report;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Период отчёта с исключённой верхней границей. */
public record ReportPeriod(LocalDate from, LocalDate to) {
    long days() {
        return ChronoUnit.DAYS.between(from, to);
    }
}
