package com.example.catalog.grpc;

import com.example.catalog.service.CatalogDataService;
import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.common.grpc.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.NoSuchElementException;

@Component
@RequiredArgsConstructor
public class CatalogGrpcServiceImpl extends CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase {

    private final CatalogDataService dataService;

    @Override
    public void getBookDetails(BookIdRequest request, StreamObserver<BookDetailsResponse> responseObserver) {
        try {
            BookDto dto = dataService.getBookDetails(request.getBookId());
            responseObserver.onNext(BookDetailsResponse.newBuilder()
                    .setId(dto.id())
                    .setTitle(dto.title())
                    .setAuthor(dto.author())
                    .setPrice(dto.price().toPlainString())
                    .build());
            responseObserver.onCompleted();
        } catch (NoSuchElementException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void getBookPrice(BookIdRequest request, StreamObserver<BookPriceResponse> responseObserver) {
        try {
            BookPriceDto dto = dataService.getBookPrice(request.getBookId());
            responseObserver.onNext(BookPriceResponse.newBuilder()
                    .setBookId(dto.bookId())
                    .setPrice(dto.price().toPlainString())
                    .setCurrency(dto.currency())
                    .build());
            responseObserver.onCompleted();
        } catch (NoSuchElementException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void checkBookAvailability(BookIdRequest request, StreamObserver<BookAvailabilityResponse> responseObserver) {
        try {
            BookAvailabilityDto dto = dataService.checkAvailability(request.getBookId());
            responseObserver.onNext(BookAvailabilityResponse.newBuilder()
                    .setBookId(dto.bookId())
                    .setAvailable(dto.available())
                    .setStockQuantity(dto.stockQuantity())
                    .build());
            responseObserver.onCompleted();
        } catch (NoSuchElementException ex) {
            responseObserver.onError(Status.NOT_FOUND.withDescription(ex.getMessage()).asRuntimeException());
        }
    }
}