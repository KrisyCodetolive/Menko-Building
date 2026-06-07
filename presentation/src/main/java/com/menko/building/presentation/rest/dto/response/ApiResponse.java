package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private final boolean     success;
    private final String      message;
    private final T           data;
    private final ErrorDetail error;
    private final String      timestamp;
    private final String      requestId;

    private ApiResponse(boolean success, String message, T data, ErrorDetail error) {
        this.success   = success;
        this.message   = message;
        this.data      = data;
        this.error     = error;
        this.timestamp = Instant.now().toString();
        this.requestId = UUID.randomUUID().toString();
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, "Opération réussie", data, null);
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, null);
    }

    public static ApiResponse<Void> success(String message) {
        return new ApiResponse<>(true, message, null, null);
    }

    public static <T> ApiResponse<T> error(ErrorDetail error) {
        return new ApiResponse<>(false, null, null, error);
    }

    public boolean     isSuccess()   { return success;   }
    public String      getMessage()  { return message;   }
    public T           getData()     { return data;      }
    public ErrorDetail getError()    { return error;     }
    public String      getTimestamp(){ return timestamp; }
    public String      getRequestId(){ return requestId; }
}
