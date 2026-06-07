package com.menko.building.domain.valueobject;

import java.util.List;

public record PageResult<T>(
        List<T> content,
        int     page,
        int     size,
        long    totalElements,
        int     totalPages,
        boolean first,
        boolean last
) {
    public static <T> PageResult<T> of(List<T> content, int page, int size, long totalElements) {
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(
                content, page, size, totalElements, totalPages,
                page == 0,
                totalPages == 0 || page >= totalPages - 1
        );
    }

    public static <T> PageResult<T> empty(int page, int size) {
        return new PageResult<>(List.of(), page, size, 0, 0, true, true);
    }
}
