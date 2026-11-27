package com.example.bookstore.service;

import com.example.bookstore.dto.BookDto;
import com.example.bookstore.entity.Book;
import com.example.bookstore.mapper.BookMapper;
import com.example.bookstore.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository repository;

    @Mock
    private BookMapper mapper;

    @InjectMocks
    private BookService bookService;

    @Test
    void findAll_whenBooksExist_returnsMappedDtoList() {
        Book book1 = Book.builder().id(1L).title("Clean Code").author("Robert Martin").price(BigDecimal.valueOf(500)).build();
        Book book2 = Book.builder().id(2L).title("Effective Java").author("Joshua Bloch").price(BigDecimal.valueOf(650)).build();
        BookDto dto1 = new BookDto(1L, "Clean Code", "Robert Martin", BigDecimal.valueOf(500));
        BookDto dto2 = new BookDto(2L, "Effective Java", "Joshua Bloch", BigDecimal.valueOf(650));

        when(repository.findAll()).thenReturn(List.of(book1, book2));
        when(mapper.toDto(book1)).thenReturn(dto1);
        when(mapper.toDto(book2)).thenReturn(dto2);

        List<BookDto> result = bookService.findAll();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Clean Code", result.get(0).title());
        assertEquals("Effective Java", result.get(1).title());
        verify(repository, times(1)).findAll();
        verify(mapper, times(2)).toDto(any(Book.class));
    }

    @Test
    void findAll_whenNoBooksExist_returnsEmptyList() {
        when(repository.findAll()).thenReturn(Collections.emptyList());

        List<BookDto> result = bookService.findAll();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(repository, times(1)).findAll();
        verifyNoInteractions(mapper);
    }

    @Test
    void findById_whenBookExists_returnsBookDto() {
        Long id = 1L;
        Book book = Book.builder().id(id).title("Clean Code").author("Robert Martin").price(BigDecimal.valueOf(500)).build();
        BookDto expectedDto = new BookDto(id, "Clean Code", "Robert Martin", BigDecimal.valueOf(500));

        when(repository.findById(id)).thenReturn(Optional.of(book));
        when(mapper.toDto(book)).thenReturn(expectedDto);

        BookDto result = bookService.findById(id);

        assertNotNull(result);
        assertEquals(id, result.id());
        assertEquals("Clean Code", result.title());
        verify(repository, times(1)).findById(id);
        verify(mapper, times(1)).toDto(book);
    }

    @Test
    void findById_whenBookDoesNotExist_throwsRuntimeException() {
        Long missingId = 99L;
        when(repository.findById(missingId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> bookService.findById(missingId));
        assertEquals("Book not found with id: " + missingId, exception.getMessage());
        verify(repository, times(1)).findById(missingId);
        verifyNoInteractions(mapper);
    }

    @Test
    void create_validBookDto_savesEntityAndReturnsDto() {
        BookDto inputDto = new BookDto(null, "Refactoring", "Martin Fowler", BigDecimal.valueOf(590));
        Book entityToSave = Book.builder().title("Refactoring").author("Martin Fowler").price(BigDecimal.valueOf(590)).build();
        Book savedEntity = Book.builder().id(10L).title("Refactoring").author("Martin Fowler").price(BigDecimal.valueOf(590)).build();
        BookDto expectedDto = new BookDto(10L, "Refactoring", "Martin Fowler", BigDecimal.valueOf(590));

        when(mapper.toEntity(inputDto)).thenReturn(entityToSave);
        when(repository.save(any(Book.class))).thenReturn(savedEntity);
        when(mapper.toDto(savedEntity)).thenReturn(expectedDto);

        BookDto result = bookService.create(inputDto);

        assertNotNull(result);
        assertEquals(10L, result.id());
        assertEquals("Refactoring", result.title());

        ArgumentCaptor<Book> bookCaptor = ArgumentCaptor.forClass(Book.class);
        verify(repository, times(1)).save(bookCaptor.capture());
        assertEquals("Refactoring", bookCaptor.getValue().getTitle());
        assertEquals("Martin Fowler", bookCaptor.getValue().getAuthor());
        assertEquals(BigDecimal.valueOf(590), bookCaptor.getValue().getPrice());
    }

    @Test
    void create_whenDtoIsNull_propagatesNullToMapperAndRepository() {
        when(mapper.toEntity(null)).thenReturn(null);
        when(repository.save(null)).thenThrow(new IllegalArgumentException("Entity must not be null"));

        assertThrows(IllegalArgumentException.class, () -> bookService.create(null));
        verify(mapper, times(1)).toEntity(null);
        verify(repository, times(1)).save(null);
    }

    @Test
    void update_whenBookExists_updatesAndReturnsDto() {
        Long id = 1L;
        BookDto updateDto = new BookDto(id, "Clean Code (2nd Ed)", "Robert C. Martin", BigDecimal.valueOf(700));
        Book existingBook = Book.builder().id(id).title("Clean Code").author("Robert Martin").price(BigDecimal.valueOf(500)).build();
        BookDto expectedDto = new BookDto(id, "Clean Code (2nd Ed)", "Robert C. Martin", BigDecimal.valueOf(700));

        when(repository.findById(id)).thenReturn(Optional.of(existingBook));
        doAnswer(invocation -> {
            BookDto src = invocation.getArgument(0);
            Book target = invocation.getArgument(1);
            target.setTitle(src.title());
            target.setAuthor(src.author());
            target.setPrice(src.price());
            return null;
        }).when(mapper).updateEntityFromDto(updateDto, existingBook);
        when(repository.save(existingBook)).thenReturn(existingBook);
        when(mapper.toDto(existingBook)).thenReturn(expectedDto);

        BookDto result = bookService.update(id, updateDto);

        assertNotNull(result);
        assertEquals("Clean Code (2nd Ed)", result.title());
        assertEquals(BigDecimal.valueOf(700), result.price());

        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(repository).save(captor.capture());
        assertEquals("Clean Code (2nd Ed)", captor.getValue().getTitle());
        assertEquals("Robert C. Martin", captor.getValue().getAuthor());
    }

    @Test
    void update_whenBookDoesNotExist_throwsRuntimeExceptionAndDoesNotSave() {
        Long missingId = 404L;
        BookDto updateDto = new BookDto(missingId, "Title", "Author", BigDecimal.TEN);
        when(repository.findById(missingId)).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> bookService.update(missingId, updateDto));
        assertEquals("Book not found with id: " + missingId, exception.getMessage());
        verify(repository, times(1)).findById(missingId);
        verify(repository, never()).save(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void delete_validId_callsRepositoryDeleteById() {
        Long id = 5L;

        bookService.delete(id);

        verify(repository, times(1)).deleteById(id);
    }

    @Test
    void delete_whenIdIsNull_throwsIllegalArgumentException() {
        doThrow(new IllegalArgumentException("Id must not be null")).when(repository).deleteById(null);

        assertThrows(IllegalArgumentException.class, () -> bookService.delete(null));
        verify(repository, times(1)).deleteById(null);
    }
}