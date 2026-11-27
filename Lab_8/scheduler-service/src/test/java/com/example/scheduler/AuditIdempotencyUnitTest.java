package com.example.scheduler;

import com.example.common.event.BookDomainEvent;
import com.example.common.event.BookEventType;
import com.example.scheduler.service.AuditLogService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuditIdempotencyUnitTest {

    @Test
    void duplicateEvent_isIgnoredAndResultRemainsIdentical() {
        AuditLogService service = new AuditLogService();
        String eventId = UUID.randomUUID().toString();
        BookDomainEvent event = new BookDomainEvent(
                eventId,
                BookEventType.BOOK_CREATED,
                1L,
                "Clean Architecture",
                "Robert Martin",
                new BigDecimal("450.00"),
                Instant.now()
        );

        boolean firstProcessed = service.processEvent(event);
        boolean secondProcessed = service.processEvent(event);

        assertTrue(firstProcessed);
        assertFalse(secondProcessed);
        assertEquals(1, service.getAuditHistory().size());
        assertEquals(1, service.getActiveBooksCount());
        assertEquals(new BigDecimal("450.00"), service.getTotalCatalogValue());
    }

    @Test
    void lifecycleEvents_createUpdateAndDelete_updateAuditStateCorrectly() {
        AuditLogService service = new AuditLogService();

        service.processEvent(new BookDomainEvent(UUID.randomUUID().toString(), BookEventType.BOOK_CREATED, 10L, "Book 1", "Author", new BigDecimal("100.00"), Instant.now()));
        service.processEvent(new BookDomainEvent(UUID.randomUUID().toString(), BookEventType.BOOK_PRICE_UPDATED, 10L, "Book 1", "Author", new BigDecimal("150.00"), Instant.now()));
        assertEquals(new BigDecimal("150.00"), service.getTotalCatalogValue());

        service.processEvent(new BookDomainEvent(UUID.randomUUID().toString(), BookEventType.BOOK_DELETED, 10L, "Book 1", "Author", new BigDecimal("150.00"), Instant.now()));
        assertEquals(0, service.getActiveBooksCount());
        assertEquals(BigDecimal.ZERO, service.getTotalCatalogValue());
    }
}