package org.example.common;

public record ApiResponse<T>(
        String code,
        String message,
        String traceId,
        T data
) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>("SUCCESS", "OK", TraceIdHolder.get(), data);
    }

    public static ApiResponse<Void> successMessage(String message) {
        return new ApiResponse<>("SUCCESS", message, TraceIdHolder.get(), null);
    }

    public static ApiResponse<Void> error(String code, String message) {
        return new ApiResponse<>(code, message, TraceIdHolder.get(), null);
    }
}
