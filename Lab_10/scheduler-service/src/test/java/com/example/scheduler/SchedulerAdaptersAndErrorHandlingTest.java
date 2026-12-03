package com.example.scheduler;

import com.example.common.dto.BookDto;
import com.example.common.grpc.*;
import com.example.scheduler.adapter.grpc.GrpcCatalogAdapter;
import com.example.scheduler.adapter.http.CatalogHttpExchangeClient;
import com.example.scheduler.adapter.http.HttpCatalogAdapter;
import com.example.scheduler.config.CatalogClientConfig;
import com.example.scheduler.config.CatalogClientProperties;
import com.example.scheduler.exception.GlobalExceptionHandler;
import com.example.scheduler.exception.RemoteResourceNotFoundException;
import com.example.scheduler.exception.RemoteServiceUnavailableException;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerAdaptersAndErrorHandlingTest {

    @Test
    void invalidTransportProperty_failsFastOnStartup() {
        CatalogClientConfig config = new CatalogClientConfig();
        CatalogClientProperties invalidProps = new CatalogClientProperties(
                "invalid-protocol",
                new CatalogClientProperties.RestProperties("http://localhost:8081", Duration.ofSeconds(1), Duration.ofSeconds(1)),
                new CatalogClientProperties.GrpcProperties("localhost", 9091, Duration.ofSeconds(1))
        );

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> config.rawCatalogAdapter(invalidProps));
        assertTrue(ex.getMessage().contains("Unsupported catalog.client.transport"));
    }

    @Test
    void httpAdapter_maps404And5xxOrTimeoutToDomainExceptions() {
        CatalogHttpExchangeClient exchangeClient = mock(CatalogHttpExchangeClient.class);
        HttpCatalogAdapter adapter = new HttpCatalogAdapter(exchangeClient);

        when(exchangeClient.getDetails(1L)).thenReturn(new BookDto(1L, "Test", "Author", new BigDecimal("100"), 3));
        assertEquals("Test", adapter.getBookDetails(1L).title());

        when(exchangeClient.getDetails(404L)).thenThrow(
                new RestClientResponseException("Not Found", 404, "Not Found", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8)
        );
        assertThrows(RemoteResourceNotFoundException.class, () -> adapter.getBookDetails(404L));

        when(exchangeClient.getDetails(503L)).thenThrow(new ResourceAccessException("Read timed out"));
        assertThrows(RemoteServiceUnavailableException.class, () -> adapter.getBookDetails(503L));
    }

    @Test
    void grpcAdapter_handlesSuccessNotFoundAndDeadlineExceeded() throws Exception {
        String serverName = InProcessServerBuilder.generateName();
        Server server = InProcessServerBuilder.forName(serverName)
                .directExecutor()
                .addService(new CatalogGrpcServiceGrpc.CatalogGrpcServiceImplBase() {
                    @Override
                    public void getBookPrice(BookIdRequest request, StreamObserver<BookPriceResponse> responseObserver) {
                        if (request.getBookId() == 1L) {
                            responseObserver.onNext(BookPriceResponse.newBuilder()
                                    .setBookId(1L).setPrice("320.50").setCurrency("UAH").build());
                            responseObserver.onCompleted();
                        } else if (request.getBookId() == 404L) {
                            responseObserver.onError(Status.NOT_FOUND.asRuntimeException());
                        } else {
                            responseObserver.onError(Status.UNAVAILABLE.asRuntimeException());
                        }
                    }
                })
                .build()
                .start();

        ManagedChannel channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();
        GrpcCatalogAdapter adapter = new GrpcCatalogAdapter(channel, Duration.ofSeconds(2));

        try {
            assertEquals(new BigDecimal("320.50"), adapter.lookupPrice(1L).price());
            assertThrows(RemoteResourceNotFoundException.class, () -> adapter.lookupPrice(404L));
            assertThrows(RemoteServiceUnavailableException.class, () -> adapter.lookupPrice(500L));
        } finally {
            adapter.shutdown();
            server.shutdownNow();
        }
    }

    @Test
    void globalExceptionHandler_translatesTo404And503() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ProblemDetail notFound = handler.handleNotFound(new RemoteResourceNotFoundException("missing", null));
        assertEquals(HttpStatus.NOT_FOUND.value(), notFound.getStatus());

        ProblemDetail unavailable = handler.handleUnavailable(new RemoteServiceUnavailableException("down", null));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE.value(), unavailable.getStatus());
    }
}
