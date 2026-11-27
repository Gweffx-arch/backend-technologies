package com.example.common.event;

import java.math.BigDecimal;
import java.time.Instant;

public record BookDomainEvent(
        String eventId,
        BookEventType eventType,
        Long bookId,
        String title,
        String author,
        BigDecimal price,
        Instant occurredAt
) {
}