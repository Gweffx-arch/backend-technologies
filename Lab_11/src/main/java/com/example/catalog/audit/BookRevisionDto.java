package com.example.catalog.audit;

import java.math.BigDecimal;
import java.time.Instant;

public record BookRevisionDto(
        Integer revisionNumber,
        String revisionType,
        Instant changedAt,
        String changedBy,
        Long bookId,
        String sku,
        String title,
        BigDecimal price
) {
}