package com.example.reporting.service;

import com.example.reporting.dto.*;
import com.example.reporting.exception.ReportLimitExceededException;
import com.example.reporting.model.OrderEntity;
import com.example.reporting.model.OrderLineEntity;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Slf4j
@Service
public class OrderReportingService {

    private final PdfRenderService pdfRenderService;
    private final ZoneId zoneId;
    private final Path storageDir;
    private final int adminMaxRows;
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private final Map<Long, OrderEntity> orders = new LinkedHashMap<>();

    public OrderReportingService(
            PdfRenderService pdfRenderService,
            @Value("${report.timezone:Europe/Kyiv}") String timezone,
            @Value("${report.storage-dir:./generated-reports}") String storageDir,
            @Value("${report.admin.max-rows:50}") int adminMaxRows) {
        this.pdfRenderService = pdfRenderService;
        this.zoneId = ZoneId.of(timezone);
        this.storageDir = Paths.get(storageDir).toAbsolutePath().normalize();
        this.adminMaxRows = adminMaxRows;
    }

    @PostConstruct
    public void initSampleOrders() throws IOException {
        Files.createDirectories(storageDir);
        orders.put(1001L, new OrderEntity(
                1001L, "Коваленко Оксана Петрівна", "oksana@example.ua", "Оплачено",
                Instant.parse("2026-12-03T14:25:00Z"), new BigDecimal("10"),
                List.of(
                        new OrderLineEntity("BK-101", "Проєктування високонавантажених систем", 1, new BigDecimal("850.00")),
                        new OrderLineEntity("BK-102", "Чистий код: створення і рефакторинг", 2, new BigDecimal("520.00")),
                        new OrderLineEntity("BK-103", "Предметно-орієнтоване проєктування DDD", 1, new BigDecimal("730.00"))
                )
        ));
        for (long id = 1002L; id != 1061L; id++) {
            orders.put(id, new OrderEntity(
                    id, "Клієнт #" + id + " (Тарас Шевченко)", "client" + id + "@example.ua",
                    id % 2 == 0 ? "Оплачено" : "В обробці",
                    Instant.parse("2026-12-01T09:00:00Z").plus(id - 1000, ChronoUnit.HOURS),
                    BigDecimal.ZERO,
                    List.of(new OrderLineEntity("BK-201", "Алгоритми: побудова та аналіз", 1, new BigDecimal("1550.00")))
            ));
        }
    }

    public byte[] generateOrderInvoicePdf(Long orderId) {
        OrderEntity order = getOrderOrThrow(orderId);
        return pdfRenderService.renderPdf("invoice.ftlh",
                Map.of("invoice", buildInvoiceView(order, "Рахунок на оплату", "INV-" + order.id())));
    }

    public byte[] generateBrokenInvoicePdf(Long orderId) {
        OrderEntity order = getOrderOrThrow(orderId);
        return pdfRenderService.renderPdf("broken-template.ftlh",
                Map.of("invoice", buildInvoiceView(order, "Рахунок на оплату", "INV-" + order.id())));
    }

    public IdempotentPdfResult getOrCreateIdempotentReceiptPdf(Long orderId) {
        OrderEntity order = getOrderOrThrow(orderId);
        Path targetFile = storageDir.resolve("receipt-order-" + order.id() + ".pdf");
        try {
            if (Files.exists(targetFile) && Files.isRegularFile(targetFile)) {
                byte[] existingBytes = Files.readAllBytes(targetFile);
                log.info("[Idempotent-PDF] Returning persisted document from disk without regeneration: {}", targetFile);
                return new IdempotentPdfResult(existingBytes, true, targetFile.toString());
            }
            InvoiceView view = buildInvoiceView(order, "Квитанція про оплату", "RCP-" + order.id());
            byte[] generatedBytes = pdfRenderService.renderPdf("invoice.ftlh", Map.of("invoice", view));
            Files.write(targetFile, generatedBytes);
            log.info("[Idempotent-PDF] Generated and persisted new immutable PDF document: {}", targetFile);
            return new IdempotentPdfResult(generatedBytes, false, targetFile.toString());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read/write idempotent PDF file: " + targetFile, e);
        }
    }

    public byte[] generateAdminOrdersListPdf(int requestedCount) {
        int count = Math.min(requestedCount, orders.size());
        if (count > adminMaxRows) {
            throw new ReportLimitExceededException(
                    "Requested " + count + " records, which exceeds configured maximum limit of " + adminMaxRows + " rows."
            );
        }
        List<AdminOrderRowView> rows = new ArrayList<>();
        BigDecimal grandTotal = BigDecimal.ZERO;
        int i = 0;
        for (OrderEntity order : orders.values()) {
            if (i++ >= count) break;
            InvoiceView calc = buildInvoiceView(order, "", "");
            rows.add(new AdminOrderRowView(
                    order.id(), dateFormatter.format(order.createdAt().atZone(zoneId)),
                    order.customerName(), order.status(), calc.totalPayable()
            ));
            grandTotal = grandTotal.add(calc.totalPayable());
        }
        AdminOrdersReportView reportView = new AdminOrdersReportView(
                dateFormatter.format(Instant.now().atZone(zoneId)), zoneId.getId(),
                rows.size(), rows, grandTotal.setScale(2, RoundingMode.HALF_UP)
        );
        return pdfRenderService.renderPdf("admin-orders-report.ftlh", Map.of("report", reportView));
    }

    public void updateOrderPriceForDemo(Long orderId, BigDecimal newFirstItemPrice) {
        OrderEntity old = getOrderOrThrow(orderId);
        List<OrderLineEntity> updatedLines = new ArrayList<>(old.lines());
        OrderLineEntity first = updatedLines.get(0);
        updatedLines.set(0, new OrderLineEntity(first.sku(), first.title(), first.quantity(), newFirstItemPrice));
        orders.put(orderId, new OrderEntity(
                old.id(), old.customerName(), old.customerEmail(), old.status(), old.createdAt(), old.discountPercent(), updatedLines
        ));
    }

    private OrderEntity getOrderOrThrow(Long orderId) {
        OrderEntity order = orders.get(orderId);
        if (order == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found: " + orderId);
        return order;
    }

    private InvoiceView buildInvoiceView(OrderEntity order, String docTitle, String docNumber) {
        List<InvoiceLineView> lineViews = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderLineEntity line : order.lines()) {
            BigDecimal lineTotal = line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            lineViews.add(new InvoiceLineView(
                    line.sku(), line.title(), line.quantity(),
                    line.unitPrice().setScale(2, RoundingMode.HALF_UP), lineTotal
            ));
        }
        BigDecimal discountPercent = order.discountPercent() != null ? order.discountPercent() : BigDecimal.ZERO;
        BigDecimal discountAmount = subtotal.multiply(discountPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalPayable = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
        return new InvoiceView(
                docTitle, docNumber, "ТОВ «Книгарня Інженера»", "41234567",
                dateFormatter.format(order.createdAt().atZone(zoneId)), zoneId.getId(),
                order.customerName(), order.customerEmail(), order.status(),
                lineViews, subtotal.setScale(2, RoundingMode.HALF_UP), discountPercent, discountAmount, totalPayable
        );
    }

    public record IdempotentPdfResult(byte[] pdfBytes, boolean servedFromStorage, String filePath) {}
}