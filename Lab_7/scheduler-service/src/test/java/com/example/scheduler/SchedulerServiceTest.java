package com.example.scheduler;

import com.example.common.dto.BookDto;
import com.example.scheduler.service.AuditReportService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchedulerServiceTest {

    @Test
    void calculateTotalCatalogValue_usesCommonBookDtoIndependently() {
        AuditReportService service = new AuditReportService();
        List<BookDto> books = List.of(
                new BookDto(1L, "Book A", "Author A", new BigDecimal("120.50")),
                new BookDto(2L, "Book B", "Author B", new BigDecimal("79.50"))
        );

        BigDecimal total = service.calculateTotalCatalogValue(books);

        assertEquals(new BigDecimal("200.00"), total);
    }
}
