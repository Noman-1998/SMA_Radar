package com.smaradar.exception;

public class ApiException extends RuntimeException {
    private final String provider;

    public ApiException(String provider, String message) {
        super(message);
        this.provider = provider;
    }

    public ApiException(String provider, String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
    }

    public String getProvider() {
        return provider;
    }
}
