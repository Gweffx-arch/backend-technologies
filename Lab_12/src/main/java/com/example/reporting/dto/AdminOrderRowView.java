package com.example.reporting.dto;

import java.math.BigDecimal;

public record AdminOrderRowView(
        Long orderId,
        String createdAtFormatted,
        String customerName,
        String status,
        BigDecimal totalAmount
) {
}