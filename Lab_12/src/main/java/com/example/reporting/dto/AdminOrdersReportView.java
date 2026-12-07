package com.example.reporting.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminOrdersReportView(
        String generatedAt,
        String timezone,
        int totalCount,
        List<AdminOrderRowView> rows,
        BigDecimal grandTotal
) {
}