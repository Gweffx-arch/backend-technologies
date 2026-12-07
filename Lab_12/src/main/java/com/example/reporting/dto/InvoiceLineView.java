package com.example.reporting.dto;

import java.math.BigDecimal;

public record InvoiceLineView(
        String sku,
        String title,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}