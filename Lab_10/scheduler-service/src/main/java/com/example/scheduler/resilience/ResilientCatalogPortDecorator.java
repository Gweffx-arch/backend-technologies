package com.example.scheduler.resilience;

import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.scheduler.exception.CircuitBreakerOpenException;
import com.example.scheduler.port.BookAvailabilityPort;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Primary
@Component
public class ResilientCatalogPortDecorator implements BookDetailsPort, BookPriceLookupPort, BookAvailabilityPort {

    private final BookDetailsPort detailsDelegate;
    private final BookPriceLookupPort priceDelegate;
    private final BookAvailabilityPort availabilityDelegate;
    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public ResilientCatalogPortDecorator(
            @Qualifier("rawCatalogAdapter") BookDetailsPort detailsDelegate,
            @Qualifier("rawCatalogAdapter") BookPriceLookupPort priceDelegate,
            @Qualifier("rawCatalogAdapter") BookAvailabilityPort availabilityDelegate,
            RetryRegistry retryRegistry,
            CircuitBreakerRegistry circuitBreakerRegistry) {
        this.detailsDelegate = detailsDelegate;
        this.priceDelegate = priceDelegate;
        this.availabilityDelegate = availabilityDelegate;
        this.retryRegistry = retryRegistry;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @PostConstruct
    void registerEventListeners() {
        retryRegistry.retry("catalogClient").getEventPublisher()
                .onRetry(event -> log.warn("[Resilience4j-Retry] Attempt #{} for '{}' due to: {}",
                        event.getNumberOfRetryAttempts(),
                        event.getName(),
                        event.getLastThrowable() != null ? event.getLastThrowable().getMessage() : "unknown"));

        circuitBreakerRegistry.circuitBreaker("catalogClient").getEventPublisher()
                .onStateTransition(event -> log.warn("[Resilience4j-CircuitBreaker] State transition for '{}': {} -> {}",
                        event.getCircuitBreakerName(),
                        event.getStateTransition().getFromState(),
                        event.getStateTransition().getToState()));
    }

    @Override
    @CircuitBreaker(name = "catalogClient", fallbackMethod = "detailsFallback")
    @Retry(name = "catalogClient")
    public BookDto getBookDetails(Long bookId) {
        return detailsDelegate.getBookDetails(bookId);
    }

    @Override
    @CircuitBreaker(name = "catalogClient", fallbackMethod = "priceFallback")
    @Retry(name = "catalogClient")
    public BookPriceDto lookupPrice(Long bookId) {
        return priceDelegate.lookupPrice(bookId);
    }

    @Override
    @CircuitBreaker(name = "catalogClient", fallbackMethod = "availabilityFallback")
    @Retry(name = "catalogClient")
    public BookAvailabilityDto checkAvailability(Long bookId) {
        return availabilityDelegate.checkAvailability(bookId);
    }

    private BookDto detailsFallback(Long bookId, CallNotPermittedException ex) {
        throw new CircuitBreakerOpenException("Catalog circuit breaker is OPEN; fast-failing getBookDetails for bookId=" + bookId, ex);
    }

    private BookPriceDto priceFallback(Long bookId, CallNotPermittedException ex) {
        throw new CircuitBreakerOpenException("Catalog circuit breaker is OPEN; fast-failing lookupPrice for bookId=" + bookId, ex);
    }

    private BookAvailabilityDto availabilityFallback(Long bookId, CallNotPermittedException ex) {
        throw new CircuitBreakerOpenException("Catalog circuit breaker is OPEN; fast-failing checkAvailability for bookId=" + bookId, ex);
    }
}