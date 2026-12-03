package com.example.scheduler.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RemoteResourceNotFoundException.class)
    public ProblemDetail handleNotFound(RemoteResourceNotFoundException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        detail.setTitle("Remote Resource Not Found");
        return detail;
    }

    @ExceptionHandler(CircuitBreakerOpenException.class)
    public ProblemDetail handleCircuitOpen(CircuitBreakerOpenException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        detail.setTitle("Circuit Breaker Open - Calls Rejected Fast");
        return detail;
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail handleUnavailable(RemoteServiceUnavailableException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        detail.setTitle("Remote Catalog Service Unavailable");
        return detail;
    }
}