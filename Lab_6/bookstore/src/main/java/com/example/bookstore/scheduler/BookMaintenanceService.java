package com.example.bookstore.scheduler;

import com.example.bookstore.entity.Book;
import com.example.bookstore.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookMaintenanceService {

    private final BookRepository bookRepository;

    @Transactional
    public int normalizeBookPrices(BigDecimal minPrice, String currency) {
        if (minPrice == null || minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Invalid minPrice parameter: " + minPrice);
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency parameter must not be blank");
        }

        List<Book> books = bookRepository.findAll();
        int updatedCount = 0;

        for (Book book : books) {
            BigDecimal currentPrice = book.getPrice();
            if (currentPrice == null || currentPrice.compareTo(minPrice) < 0) {
                book.setPrice(minPrice.setScale(2, RoundingMode.HALF_UP));
                bookRepository.save(book);
                updatedCount++;
            }
        }

        log.info("Price normalization completed ({}): updated {} books to minPrice={}", currency, updatedCount, minPrice);
        return updatedCount;
    }

    @Transactional(readOnly = true)
    public CatalogReport generateCatalogReport(String reportType, int maxRetries) {
        if (reportType == null || reportType.isBlank()) {
            throw new IllegalArgumentException("Report type must not be blank");
        }
        if (maxRetries < 1) {
            throw new IllegalArgumentException("maxRetries must be at least 1");
        }

        int attempt = 0;
        while (true) {
            attempt++;
            try {
                List<Book> books = bookRepository.findAll();
                long totalBooks = books.size();
                BigDecimal totalValue = books.stream()
                        .map(b -> b.getPrice() != null ? b.getPrice() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                CatalogReport report = new CatalogReport(reportType, totalBooks, totalValue);
                log.info("Generated catalog report [{}]: totalBooks={}, totalValue={}", reportType, totalBooks, totalValue);
                return report;
            } catch (RuntimeException ex) {
                log.error("Failed to generate catalog report [{}] on attempt {}/{}", reportType, attempt, maxRetries, ex);
                if (attempt >= maxRetries) {
                    throw ex;
                }
            }
        }
    }

    public record CatalogReport(String reportType, long totalBooks, BigDecimal totalValue) {
    }
}