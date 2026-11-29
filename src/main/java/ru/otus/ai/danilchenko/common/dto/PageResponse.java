package ru.otus.ai.danilchenko.common.dto;

import java.util.List;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
    public PageResponse(List<T> content, int page, int size, long totalElements) {
        this(content, page, size, totalElements, Math.toIntExact(Math.ceilDiv(totalElements, size)));
    }
}
