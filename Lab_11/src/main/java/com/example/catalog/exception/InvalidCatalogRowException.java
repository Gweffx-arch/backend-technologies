package com.example.catalog.exception;

public class InvalidCatalogRowException extends RuntimeException {
    public InvalidCatalogRowException(String message) {
        super(message);
    }
}