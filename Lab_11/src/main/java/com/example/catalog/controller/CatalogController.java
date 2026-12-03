package com.example.catalog.controller;

import com.example.catalog.audit.BookHistoryService;
import com.example.catalog.audit.BookRevisionDto;
import com.example.catalog.entity.Book;
import com.example.catalog.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CatalogController {

    private final BookRepository bookRepository;
    private final BookHistoryService historyService;

    public record UpsertBookRequest(String sku, String title, BigDecimal price, Integer stock) {
    }

    @GetMapping("/api/public/books")
    public List<Book> getAllBooks() {
        return bookRepository.findAll();
    }

    @PostMapping("/api/books")
    @ResponseStatus(HttpStatus.CREATED)
    public Book createBook(@RequestBody UpsertBookRequest req) {
        Book book = Book.builder()
                .sku(req.sku())
                .title(req.title())
                .price(req.price())
                .stock(req.stock() != null ? req.stock() : 0)
                .build();
        return bookRepository.save(book);
    }

    @PutMapping("/api/books/{id}")
    public Book updateBook(@PathVariable("id") Long id, @RequestBody UpsertBookRequest req) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        book.setTitle(req.title());
        book.setPrice(req.price());
        if (req.stock() != null) {
            book.setStock(req.stock());
        }
        return bookRepository.save(book);
    }

    @PatchMapping("/api/books/{id}/stock")
    public Book updateBookStock(@PathVariable("id") Long id, @RequestParam("stock") int stock) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found"));
        book.setStock(stock);
        return bookRepository.save(book);
    }

    @GetMapping("/api/admin/books/{id}/history")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BookRevisionDto> getBookHistory(@PathVariable("id") Long id) {
        return historyService.getBookHistory(id);
    }
}