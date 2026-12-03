package com.example.scheduler;

import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.scheduler.exception.RemoteResourceNotFoundException;
import com.example.scheduler.exception.RemoteServiceUnavailableException;
import com.example.scheduler.port.BookAvailabilityPort;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import com.example.scheduler.repository.ProcurementOrderRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.core.SimpleLock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.main.allow-bean-definition-overriding=true")
@AutoConfigureMockMvc
class Lab10ResilienceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @Autowired
    private ProcurementOrderRepository orderRepository;

    @Autowired
    private LockProvider lockProvider;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean(name = "rawCatalogAdapter")
    private TestCatalogAdapter rawCatalogAdapter;

    interface TestCatalogAdapter extends BookDetailsPort, BookPriceLookupPort, BookAvailabilityPort {
    }

    @BeforeEach
    void resetState() {
        circuitBreakerRegistry.circuitBreaker("catalogClient").reset();
        orderRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM shedlock");
    }

    @Test
    void resilience4j_retriesTransientFailures_opensCircuitBreaker_andIgnoresNotFound() throws Exception {
        when(rawCatalogAdapter.getBookDetails(404L))
                .thenThrow(new RemoteResourceNotFoundException("Not found", null));

        mockMvc.perform(get("/api/procurement/quote/404"))
                .andExpect(status().isNotFound());

        verify(rawCatalogAdapter, times(1)).getBookDetails(404L);
        assertEquals(CircuitBreaker.State.CLOSED,
                circuitBreakerRegistry.circuitBreaker("catalogClient").getState());

        when(rawCatalogAdapter.getBookDetails(500L))
                .thenThrow(new RemoteServiceUnavailableException("Connection refused", null));

        mockMvc.perform(get("/api/procurement/quote/500"))
                .andExpect(status().isServiceUnavailable());
        verify(rawCatalogAdapter, times(3)).getBookDetails(500L);

        mockMvc.perform(get("/api/procurement/quote/500"))
                .andExpect(status().isServiceUnavailable());
        assertEquals(CircuitBreaker.State.OPEN,
                circuitBreakerRegistry.circuitBreaker("catalogClient").getState());

        int callsBeforeOpen = mockingDetails(rawCatalogAdapter).getInvocations().size();

        mockMvc.perform(get("/api/procurement/quote/500"))
                .andExpect(status().isServiceUnavailable());
        assertEquals(callsBeforeOpen, mockingDetails(rawCatalogAdapter).getInvocations().size());
    }

    @Test
    void idempotencyKey_cachesPerUser_doesNotCache5xx_andWorksWithoutKey() throws Exception {
        String payload = "{\"bookId\":1,\"quantity\":2}";

        // 1. Simulate outage -> returns 503 and must NOT cache 5xx response
        when(rawCatalogAdapter.getBookDetails(1L))
                .thenThrow(new RemoteServiceUnavailableException("Temporary outage", null));

        mockMvc.perform(post("/api/procurement/orders")
                        .header("X-User-Id", "user-1")
                        .header("Idempotency-Key", "key-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isServiceUnavailable());
        assertEquals(0, orderRepository.count());

        // 2. Service recovers -> reset CB & stub valid response, retry with same key succeeds (201)
        circuitBreakerRegistry.circuitBreaker("catalogClient").reset();
        reset(rawCatalogAdapter);
        when(rawCatalogAdapter.getBookDetails(1L))
                .thenReturn(new BookDto(1L, "Clean Architecture", "Robert C. Martin", new BigDecimal("540.00"), 10));
        when(rawCatalogAdapter.lookupPrice(1L))
                .thenReturn(new BookPriceDto(1L, new BigDecimal("540.00"), "UAH"));

        String firstResponse = mockMvc.perform(post("/api/procurement/orders")
                        .header("X-User-Id", "user-1")
                        .header("Idempotency-Key", "key-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertEquals(1, orderRepository.count());

        // 3. Duplicate request from same user & key returns exact same response without creating 2nd order
        String duplicateResponse = mockMvc.perform(post("/api/procurement/orders")
                        .header("X-User-Id", "user-1")
                        .header("Idempotency-Key", "key-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertEquals(firstResponse, duplicateResponse);
        assertEquals(1, orderRepository.count());

        // 4. Same Idempotency-Key from a DIFFERENT user creates a separate order
        mockMvc.perform(post("/api/procurement/orders")
                        .header("X-User-Id", "user-2")
                        .header("Idempotency-Key", "key-100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
        assertEquals(2, orderRepository.count());

        // 5. Request without Idempotency-Key works normally and creates a new order
        mockMvc.perform(post("/api/procurement/orders")
                        .header("X-User-Id", "user-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
        assertEquals(3, orderRepository.count());
    }

    @Test
    void shedLock_allowsOnlyOneInstanceToAcquireLockAtATime() {
        LockConfiguration lockConfig = new LockConfiguration(
                Instant.now(),
                "TestDistributedLock_CatalogAudit",
                Duration.ofSeconds(10),
                Duration.ofSeconds(2)
        );

        Optional<SimpleLock> instance1Lock = lockProvider.lock(lockConfig);
        assertTrue(instance1Lock.isPresent(), "First instance must acquire the DB lock");

        Optional<SimpleLock> instance2Lock = lockProvider.lock(lockConfig);
        assertTrue(instance2Lock.isEmpty(), "Second instance must be blocked while lock is held");

        instance1Lock.get().unlock();
    }
}