package com.example.scheduler.adapter.http;

import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.scheduler.exception.RemoteResourceNotFoundException;
import com.example.scheduler.exception.RemoteServiceUnavailableException;
import com.example.scheduler.port.BookAvailabilityPort;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.function.Supplier;

@RequiredArgsConstructor
public class HttpCatalogAdapter implements BookDetailsPort, BookPriceLookupPort, BookAvailabilityPort {

    private final CatalogHttpExchangeClient httpClient;

    @Override
    public BookDto getBookDetails(Long bookId) {
        return execute(() -> httpClient.getDetails(bookId), bookId);
    }

    @Override
    public BookPriceDto lookupPrice(Long bookId) {
        return execute(() -> httpClient.getPrice(bookId), bookId);
    }

    @Override
    public BookAvailabilityDto checkAvailability(Long bookId) {
        return execute(() -> httpClient.getAvailability(bookId), bookId);
    }

    private <T> T execute(Supplier<T> call, Long bookId) {
        try {
            return call.get();
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new RemoteResourceNotFoundException("Book not found via HTTP: id=" + bookId, ex);
            }
            throw new RemoteServiceUnavailableException("Catalog HTTP error: " + ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            throw new RemoteServiceUnavailableException("Catalog HTTP service unreachable or timed out", ex);
        }
    }
}