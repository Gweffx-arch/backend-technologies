package com.example.reporting.exception;

public class ReportLimitExceededException extends RuntimeException {
    public ReportLimitExceededException(String message) {
        super(message);
    }
}