package com.example.catalog.service;

import com.example.catalog.entity.Book;
import com.example.catalog.repository.BookRepository;
import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class CatalogDataService {

    private final BookRepository repository;

    @PostConstruct
    void initSeedData() {
        if (repository.count() == 0) {
            repository.save(Book.builder()
                    .title("Clean Architecture")
                    .author("Robert C. Martin")
                    .price(new BigDecimal("540.00"))
                    .stockQuantity(12)
                    .build());
            repository.save(Book.builder()
                    .title("Designing Data-Intensive Applications")
                    .author("Martin Kleppmann")
                    .price(new BigDecimal("890.00"))
                    .stockQuantity(0)
                    .build());
        }
    }

    public BookDto getBookDetails(Long id) {
        Book book = findBookOrThrow(id);
        return new BookDto(book.getId(), book.getTitle(), book.getAuthor(), book.getPrice(), book.getStockQuantity());
    }

    public BookPriceDto getBookPrice(Long id) {
        Book book = findBookOrThrow(id);
        return new BookPriceDto(book.getId(), book.getPrice(), "UAH");
    }

    public BookAvailabilityDto checkAvailability(Long id) {
        Book book = findBookOrThrow(id);
        int qty = book.getStockQuantity() != null ? book.getStockQuantity() : 0;
        return new BookAvailabilityDto(book.getId(), qty > 0, qty);
    }

    private Book findBookOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Book not found with id=" + id));
    }
}