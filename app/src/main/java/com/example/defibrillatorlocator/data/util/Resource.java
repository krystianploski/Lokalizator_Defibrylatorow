package com.example.defibrillatorlocator.data.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Generic container class holding data payload and status (SUCCESS, ERROR, LOADING)
 * for managing network & repository request state across application layers.
 *
 * @param <T> Payload data type
 */
public class Resource<T> {

    public enum Status {
        SUCCESS,
        ERROR,
        LOADING
    }

    public enum ErrorType {
        NONE,
        NETWORK_UNAVAILABLE,
        TLS_SSL_ERROR,
        WAF_BLOCKED,
        SERVER_ERROR,
        PARSE_ERROR,
        UNKNOWN
    }

    @NonNull
    private final Status status;

    @Nullable
    private final T data;

    @Nullable
    private final String message;

    @NonNull
    private final ErrorType errorType;

    @Nullable
    private final Throwable cause;

    private Resource(@NonNull Status status, @Nullable T data, @Nullable String message, @NonNull ErrorType errorType, @Nullable Throwable cause) {
        this.status = status;
        this.data = data;
        this.message = message;
        this.errorType = errorType;
        this.cause = cause;
    }

    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, null, ErrorType.NONE, null);
    }

    public static <T> Resource<T> success(@Nullable T data, @Nullable String message) {
        return new Resource<>(Status.SUCCESS, data, message, ErrorType.NONE, null);
    }

    public static <T> Resource<T> error(@NonNull String message, @Nullable T data) {
        return new Resource<>(Status.ERROR, data, message, ErrorType.UNKNOWN, null);
    }

    public static <T> Resource<T> error(@NonNull String message, @Nullable T data, @NonNull ErrorType errorType, @Nullable Throwable cause) {
        return new Resource<>(Status.ERROR, data, message, errorType, cause);
    }

    public static <T> Resource<T> error(@NonNull String message, @NonNull ErrorType errorType, @Nullable Throwable cause) {
        return new Resource<>(Status.ERROR, null, message, errorType, cause);
    }

    public static <T> Resource<T> loading(@Nullable T data) {
        return new Resource<>(Status.LOADING, data, null, ErrorType.NONE, null);
    }

    public static <T> Resource<T> loading() {
        return new Resource<>(Status.LOADING, null, null, ErrorType.NONE, null);
    }

    @NonNull
    public Status getStatus() {
        return status;
    }

    @Nullable
    public T getData() {
        return data;
    }

    @Nullable
    public String getMessage() {
        return message;
    }

    @NonNull
    public ErrorType getErrorType() {
        return errorType;
    }

    @Nullable
    public Throwable getCause() {
        return cause;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public boolean isError() {
        return status == Status.ERROR;
    }

    public boolean isLoading() {
        return status == Status.LOADING;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Resource<?> resource = (Resource<?>) o;
        return status == resource.status &&
                Objects.equals(data, resource.data) &&
                Objects.equals(message, resource.message) &&
                errorType == resource.errorType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, data, message, errorType);
    }

    @NonNull
    @Override
    public String toString() {
        return "Resource{" +
                "status=" + status +
                ", data=" + data +
                ", message='" + message + '\'' +
                ", errorType=" + errorType +
                ", cause=" + cause +
                '}';
    }
}
