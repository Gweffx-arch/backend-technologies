package com.example.reporting.dto;

import java.math.BigDecimal;
import java.util.List;

public record InvoiceView(
        String documentTitle,
        String documentNumber,
        String sellerName,
        String sellerTaxId,
        String formattedDate,
        String timezone,
        String customerName,
        String customerEmail,
        String orderStatus,
        List<InvoiceLineView> lines,
        BigDecimal subtotal,
        BigDecimal discountPercent,
        BigDecimal discountAmount,
        BigDecimal totalPayable
) {
}