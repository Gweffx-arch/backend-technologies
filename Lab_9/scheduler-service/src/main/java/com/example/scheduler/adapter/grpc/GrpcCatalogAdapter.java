package com.example.scheduler.adapter.grpc;

import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.common.grpc.*;
import com.example.scheduler.exception.RemoteResourceNotFoundException;
import com.example.scheduler.exception.RemoteServiceUnavailableException;
import com.example.scheduler.port.BookAvailabilityPort;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

public class GrpcCatalogAdapter implements BookDetailsPort, BookPriceLookupPort, BookAvailabilityPort {

    private final ManagedChannel channel;
    private final CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub blockingStub;
    private final Duration deadline;

    public GrpcCatalogAdapter(ManagedChannel channel, Duration deadline) {
        this.channel = channel;
        this.blockingStub = CatalogGrpcServiceGrpc.newBlockingStub(channel);
        this.deadline = deadline;
    }

    @Override
    public BookDto getBookDetails(Long bookId) {
        BookDetailsResponse response = execute(() -> stubWithDeadline()
                .getBookDetails(BookIdRequest.newBuilder().setBookId(bookId).build()), bookId);
        return new BookDto(
                response.getId(),
                response.getTitle(),
                response.getAuthor(),
                new BigDecimal(response.getPrice()),
                null
        );
    }

    @Override
    public BookPriceDto lookupPrice(Long bookId) {
        BookPriceResponse response = execute(() -> stubWithDeadline()
                .getBookPrice(BookIdRequest.newBuilder().setBookId(bookId).build()), bookId);
        return new BookPriceDto(
                response.getBookId(),
                new BigDecimal(response.getPrice()),
                response.getCurrency()
        );
    }

    @Override
    public BookAvailabilityDto checkAvailability(Long bookId) {
        BookAvailabilityResponse response = execute(() -> stubWithDeadline()
                .checkBookAvailability(BookIdRequest.newBuilder().setBookId(bookId).build()), bookId);
        return new BookAvailabilityDto(
                response.getBookId(),
                response.getAvailable(),
                response.getStockQuantity()
        );
    }

    private CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stubWithDeadline() {
        return blockingStub.withDeadlineAfter(deadline.toMillis(), TimeUnit.MILLISECONDS);
    }

    private <T> T execute(Supplier<T> call, Long bookId) {
        try {
            return call.get();
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new RemoteResourceNotFoundException("Book not found via gRPC: id=" + bookId, ex);
            }
            throw new RemoteServiceUnavailableException("Catalog gRPC error: " + ex.getStatus().getCode(), ex);
        }
    }

    @PreDestroy
    public void shutdown() {
        channel.shutdownNow();
    }
}