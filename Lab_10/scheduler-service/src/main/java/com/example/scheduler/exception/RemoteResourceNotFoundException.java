package com.example.scheduler.exception;

public class RemoteResourceNotFoundException extends RuntimeException {
    public RemoteResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}