package com.example.scheduler.controller;

import com.example.common.event.BookDomainEvent;
import com.example.scheduler.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditController {

    private final AuditLogService auditLogService;

    @GetMapping("/events")
    public List<BookDomainEvent> getProcessedEvents() {
        return auditLogService.getAuditHistory();
    }

    @GetMapping("/summary")
    public Map<String, Object> getSummary() {
        return Map.of(
                "processedEventsCount", auditLogService.getAuditHistory().size(),
                "activeBooksCount", auditLogService.getActiveBooksCount(),
                "totalCatalogValue", auditLogService.getTotalCatalogValue()
        );
    }
}