package com.example.bookstore.controller;

import com.example.bookstore.dto.BookDto;
import com.example.bookstore.service.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookRestControllerTest {

    @Mock
    private BookService service;

    @InjectMocks
    private BookRestController controller;

    @Test
    void getAll_returnsListOfBooks() {
        List<BookDto> books = List.of(
                new BookDto(1L, "Clean Code", "Robert Martin", BigDecimal.valueOf(500)),
                new BookDto(2L, "Effective Java", "Joshua Bloch", BigDecimal.valueOf(650))
        );
        when(service.findAll()).thenReturn(books);

        List<BookDto> result = controller.getAll();

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(service, times(1)).findAll();
    }

    @Test
    void getById_existingId_returnsBookDto() {
        Long id = 1L;
        BookDto dto = new BookDto(id, "Clean Code", "Robert Martin", BigDecimal.valueOf(500));
        when(service.findById(id)).thenReturn(dto);

        BookDto result = controller.getById(id);

        assertNotNull(result);
        assertEquals(id, result.id());
        assertEquals("Clean Code", result.title());
        verify(service, times(1)).findById(id);
    }

    @Test
    void getById_missingId_throwsRuntimeException() {
        Long missingId = 99L;
        when(service.findById(missingId)).thenThrow(new RuntimeException("Book not found with id: " + missingId));

        assertThrows(RuntimeException.class, () -> controller.getById(missingId));
        verify(service, times(1)).findById(missingId);
    }

    @Test
    void create_validDto_returnsCreatedBookDto() {
        BookDto input = new BookDto(null, "Refactoring", "Martin Fowler", BigDecimal.valueOf(590));
        BookDto created = new BookDto(10L, "Refactoring", "Martin Fowler", BigDecimal.valueOf(590));
        when(service.create(input)).thenReturn(created);

        BookDto result = controller.create(input);

        assertNotNull(result);
        assertEquals(10L, result.id());
        verify(service, times(1)).create(input);
    }

    @Test
    void update_existingId_returnsUpdatedBookDto() {
        Long id = 1L;
        BookDto updateDto = new BookDto(id, "Updated Title", "Updated Author", BigDecimal.valueOf(700));
        when(service.update(id, updateDto)).thenReturn(updateDto);

        BookDto result = controller.update(id, updateDto);

        assertNotNull(result);
        assertEquals("Updated Title", result.title());
        verify(service, times(1)).update(id, updateDto);
    }

    @Test
    void delete_validId_callsServiceDelete() {
        Long id = 5L;

        controller.delete(id);

        verify(service, times(1)).delete(id);
    }
}
