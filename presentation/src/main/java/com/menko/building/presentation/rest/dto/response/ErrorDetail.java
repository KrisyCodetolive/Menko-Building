package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDetail(
        String       code,
        String       message,
        List<String> details,
        String       path
) {
    public static ErrorDetail of(String code, String message, String path) {
        return new ErrorDetail(code, message, null, path);
    }

    public static ErrorDetail of(String code, String message, List<String> details, String path) {
        return new ErrorDetail(code, message, details.isEmpty() ? null : details, path);
    }
}
