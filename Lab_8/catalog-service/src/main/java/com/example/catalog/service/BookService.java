package com.example.catalog.service;

import com.example.catalog.entity.Book;
import com.example.catalog.mapper.BookMapper;
import com.example.catalog.repository.BookRepository;
import com.example.common.dto.BookDto;
import com.example.common.event.BookDomainEvent;
import com.example.common.event.BookEventType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookRepository repository;
    private final BookMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<BookDto> findAll() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public BookDto findById(Long id) {
        return repository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + id));
    }

    @Transactional
    public BookDto create(BookDto dto) {
        if (dto.price() == null || dto.price().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Book price must be non-negative");
        }
        Book saved = repository.save(mapper.toEntity(dto));
        eventPublisher.publishEvent(new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_CREATED,
                saved.getId(),
                saved.getTitle(),
                saved.getAuthor(),
                saved.getPrice(),
                Instant.now()
        ));
        return mapper.toDto(saved);
    }

    @Transactional
    public BookDto updatePrice(Long id, BigDecimal newPrice) {
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("New price must be non-negative");
        }
        Book book = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + id));
        book.setPrice(newPrice);
        Book saved = repository.save(book);
        eventPublisher.publishEvent(new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_PRICE_UPDATED,
                saved.getId(),
                saved.getTitle(),
                saved.getAuthor(),
                saved.getPrice(),
                Instant.now()
        ));
        return mapper.toDto(saved);
    }

    @Transactional
    public void delete(Long id) {
        Book book = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + id));
        repository.delete(book);
        eventPublisher.publishEvent(new BookDomainEvent(
                UUID.randomUUID().toString(),
                BookEventType.BOOK_DELETED,
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getPrice(),
                Instant.now()
        ));
    }
}