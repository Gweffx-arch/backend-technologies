package com.example.catalog;

import com.example.catalog.entity.Book;
import com.example.catalog.mapper.BookMapper;
import com.example.catalog.repository.BookRepository;
import com.example.catalog.service.BookService;
import com.example.common.dto.BookDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock
    private BookRepository repository;

    @Mock
    private BookMapper mapper;

    @InjectMocks
    private BookService service;

    @Test
    void findAll_returnsMappedBooksFromCommonDto() {
        Book book = Book.builder().id(1L).title("Clean Code").author("Robert Martin").price(BigDecimal.valueOf(500)).build();
        BookDto dto = new BookDto(1L, "Clean Code", "Robert Martin", BigDecimal.valueOf(500));

        when(repository.findAll()).thenReturn(List.of(book));
        when(mapper.toDto(book)).thenReturn(dto);

        List<BookDto> result = service.findAll();

        assertEquals(1, result.size());
        assertEquals("Clean Code", result.get(0).title());
        verify(repository, times(1)).findAll();
    }
}