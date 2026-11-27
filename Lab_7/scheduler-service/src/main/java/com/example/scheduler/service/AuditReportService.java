package com.example.scheduler.service;

import com.example.common.dto.BookDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
public class AuditReportService {

    public BigDecimal calculateTotalCatalogValue(List<BookDto> books) {
        BigDecimal total = books.stream()
                .map(b -> b.price() != null ? b.price() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        log.info("Calculated total catalog value for {} books: {}", books.size(), total);
        return total;
    }
}
