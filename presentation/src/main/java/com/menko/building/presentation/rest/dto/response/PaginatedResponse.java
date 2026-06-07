package com.menko.building.presentation.rest.dto.response;

import java.util.List;

public record PaginatedResponse<T>(
        List<T>  content,
        int      page,
        int      size,
        long     totalElements,
        int      totalPages,
        boolean  first,
        boolean  last
) {}
