package com.example.reporting.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderEntity(
        Long id,
        String customerName,
        String customerEmail,
        String status,
        Instant createdAt,
        BigDecimal discountPercent,
        List<OrderLineEntity> lines
) {
}