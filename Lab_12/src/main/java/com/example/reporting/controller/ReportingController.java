package com.example.reporting.controller;

import com.example.reporting.exception.ReportGenerationException;
import com.example.reporting.exception.ReportLimitExceededException;
import com.example.reporting.service.OrderReportingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ReportingController {

    private final OrderReportingService reportingService;

    @GetMapping("/api/orders/{id}/invoice")
    public ResponseEntity<byte[]> downloadOrderInvoice(@PathVariable("id") Long id) {
        byte[] pdf = reportingService.generateOrderInvoicePdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("invoice-" + id + ".pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/api/orders/{id}/receipt")
    public ResponseEntity<byte[]> downloadIdempotentReceipt(@PathVariable("id") Long id) {
        OrderReportingService.IdempotentPdfResult result = reportingService.getOrCreateIdempotentReceiptPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("receipt-" + id + ".pdf").build().toString())
                .header("X-Document-Cached", String.valueOf(result.servedFromStorage()))
                .contentType(MediaType.APPLICATION_PDF)
                .body(result.pdfBytes());
    }

    @GetMapping("/api/orders/{id}/broken-invoice")
    public ResponseEntity<byte[]> downloadBrokenInvoice(@PathVariable("id") Long id) {
        byte[] pdf = reportingService.generateBrokenInvoicePdf(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/api/admin/reports/orders")
    public ResponseEntity<byte[]> downloadAdminOrdersReport(
            @RequestParam(name = "limit", defaultValue = "25") int limit) {
        byte[] pdf = reportingService.generateAdminOrdersListPdf(limit);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("admin-orders-report.pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @ExceptionHandler(ReportLimitExceededException.class)
    public ResponseEntity<?> handleLimitExceeded(ReportLimitExceededException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of(
                "timestamp", Instant.now().toString(),
                "error", "REPORT_LIMIT_EXCEEDED",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(ReportGenerationException.class)
    public ResponseEntity<?> handleRenderError(ReportGenerationException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "timestamp", Instant.now().toString(),
                "error", "REPORT_GENERATION_FAILED",
                "message", ex.getMessage()
        ));
    }
}
