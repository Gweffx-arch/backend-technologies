package com.example.reporting.model;

import java.math.BigDecimal;

public record OrderLineEntity(
        String sku,
        String title,
        int quantity,
        BigDecimal unitPrice
) {
}