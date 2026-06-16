package com.spacebook.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;

/**
 * Standard API response envelope.
 * All endpoints return this wrapper.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    private boolean success;
    private T data;
    private ApiError error;
    private Meta meta;

    public ApiResponse() {}

    public ApiResponse(boolean success, T data, ApiError error, Meta meta) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.meta = meta;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public T getData() { return data; }
    public void setData(T data) { this.data = data; }

    public ApiError getError() { return error; }
    public void setError(ApiError error) { this.error = error; }

    public Meta getMeta() { return meta; }
    public void setMeta(Meta meta) { this.meta = meta; }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ApiError {
        private String code;
        private String message;
        private String field;

        public ApiError() {}

        public ApiError(String code, String message, String field) {
            this.code = code;
            this.message = message;
            this.field = field;
        }

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }

        public String getField() { return field; }
        public void setField(String field) { this.field = field; }
    }

    public static class Meta {
        private String requestId;
        private String timestamp;

        public Meta() {}

        public Meta(String requestId, String timestamp) {
            this.requestId = requestId;
            this.timestamp = timestamp;
        }

        public String getRequestId() { return requestId; }
        public void setRequestId(String requestId) { this.requestId = requestId; }

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

        public static MetaBuilder builder() {
            return new MetaBuilder();
        }

        public static class MetaBuilder {
            private String requestId;
            private String timestamp;

            public MetaBuilder requestId(String requestId) { this.requestId = requestId; return this; }
            public MetaBuilder timestamp(String timestamp) { this.timestamp = timestamp; return this; }

            public Meta build() {
                return new Meta(requestId, timestamp);
            }
        }
    }

    public static <T> ApiResponseBuilder<T> builder() {
        return new ApiResponseBuilder<>();
    }

    public static class ApiResponseBuilder<T> {
        private boolean success;
        private T data;
        private ApiError error;
        private Meta meta;

        public ApiResponseBuilder<T> success(boolean success) { this.success = success; return this; }
        public ApiResponseBuilder<T> data(T data) { this.data = data; return this; }
        public ApiResponseBuilder<T> error(ApiError error) { this.error = error; return this; }
        public ApiResponseBuilder<T> meta(Meta meta) { this.meta = meta; return this; }

        public ApiResponse<T> build() {
            return new ApiResponse<>(success, data, error, meta);
        }
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .meta(Meta.builder()
                        .requestId(UUID.randomUUID().toString())
                        .timestamp(Instant.now().toString())
                        .build())
                .build();
    }

    public static <T> ApiResponse<T> error(String code, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(new ApiError(code, message, null))
                .meta(Meta.builder()
                        .requestId(UUID.randomUUID().toString())
                        .timestamp(Instant.now().toString())
                        .build())
                .build();
    }

    public static <T> ApiResponse<T> error(String code, String message, String field) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(new ApiError(code, message, field))
                .meta(Meta.builder()
                        .requestId(UUID.randomUUID().toString())
                        .timestamp(Instant.now().toString())
                        .build())
                .build();
    }
}
