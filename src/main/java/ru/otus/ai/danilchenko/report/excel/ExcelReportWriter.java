package ru.otus.ai.danilchenko.report.excel;

public interface ExcelReportWriter<T> {
    byte[] write(T report);
}
