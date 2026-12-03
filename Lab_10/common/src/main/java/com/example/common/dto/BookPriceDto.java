package com.example.common.dto;

import java.math.BigDecimal;

public record BookPriceDto(
        Long bookId,
        BigDecimal price,
        String currency
) {
}