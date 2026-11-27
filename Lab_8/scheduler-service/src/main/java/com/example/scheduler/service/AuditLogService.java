package com.example.scheduler.service;

import com.example.common.event.BookDomainEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Service
public class AuditLogService {

    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();
    private final List<BookDomainEvent> auditHistory = new CopyOnWriteArrayList<>();
    private final Map<Long, BigDecimal> activeBookPrices = new ConcurrentHashMap<>();

    public boolean processEvent(BookDomainEvent event) {
        if (event == null || event.eventId() == null) {
            return false;
        }
        if (!processedEventIds.add(event.eventId())) {
            log.info("Duplicate event ignored (idempotency check): eventId={}", event.eventId());
            return false;
        }

        auditHistory.add(event);
        switch (event.eventType()) {
            case BOOK_CREATED, BOOK_PRICE_UPDATED -> {
                if (event.bookId() != null && event.price() != null) {
                    activeBookPrices.put(event.bookId(), event.price());
                }
            }
            case BOOK_DELETED -> {
                if (event.bookId() != null) {
                    activeBookPrices.remove(event.bookId());
                }
            }
        }
        log.info("Processed event: type={}, eventId={}, bookId={}",
                event.eventType(), event.eventId(), event.bookId());
        return true;
    }

    public List<BookDomainEvent> getAuditHistory() {
        return List.copyOf(auditHistory);
    }

    public BigDecimal getTotalCatalogValue() {
        return activeBookPrices.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int getActiveBooksCount() {
        return activeBookPrices.size();
    }
}