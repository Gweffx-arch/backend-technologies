package com.example.catalog;

import com.example.common.grpc.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "catalog.grpc.server.enabled=true",
        "catalog.grpc.server.port=19091"
})
class CatalogGrpcServiceTest {

    @Test
    void grpcServerReturnsBookDetailsAndNotFoundForMissingId() {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 19091)
                .usePlaintext()
                .build();
        try {
            CatalogGrpcServiceGrpc.CatalogGrpcServiceBlockingStub stub =
                    CatalogGrpcServiceGrpc.newBlockingStub(channel);

            BookDetailsResponse details = stub.getBookDetails(BookIdRequest.newBuilder().setBookId(1L).build());
            assertEquals("Clean Architecture", details.getTitle());

            BookPriceResponse price = stub.getBookPrice(BookIdRequest.newBuilder().setBookId(1L).build());
            assertEquals("540.00", price.getPrice());

            BookAvailabilityResponse availability = stub.checkBookAvailability(BookIdRequest.newBuilder().setBookId(2L).build());
            assertFalse(availability.getAvailable());

            StatusRuntimeException ex = assertThrows(StatusRuntimeException.class,
                    () -> stub.getBookDetails(BookIdRequest.newBuilder().setBookId(999L).build()));
            assertEquals(Status.Code.NOT_FOUND, ex.getStatus().getCode());
        } finally {
            channel.shutdownNow();
        }
    }
}