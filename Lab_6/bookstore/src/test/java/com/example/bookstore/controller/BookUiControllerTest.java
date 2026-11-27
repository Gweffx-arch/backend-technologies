package com.example.bookstore.controller;

import com.example.bookstore.dto.BookDto;
import com.example.bookstore.service.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.Model;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookUiControllerTest {

    @Mock
    private BookService service;

    @Mock
    private Model model;

    @InjectMocks
    private BookUiController controller;

    @Test
    void listBooks_addsAttributesAndReturnsBooksView() {
        List<BookDto> books = List.of(
                new BookDto(1L, "Clean Code", "Robert Martin", BigDecimal.valueOf(500))
        );
        when(service.findAll()).thenReturn(books);

        String viewName = controller.listBooks(model);

        assertEquals("books", viewName);
        verify(service, times(1)).findAll();
        verify(model, times(1)).addAttribute("books", books);
        verify(model, times(1)).addAttribute(eq("newBook"), any(BookDto.class));
    }

    @Test
    void addBook_callsServiceCreateAndRedirects() {
        BookDto newBook = new BookDto(null, "Dune", "Frank Herbert", BigDecimal.valueOf(450));

        String viewName = controller.addBook(newBook);

        assertEquals("redirect:/ui/books", viewName);
        verify(service, times(1)).create(newBook);
    }

    @Test
    void deleteBook_callsServiceDeleteAndRedirects() {
        Long id = 1L;

        String viewName = controller.deleteBook(id);

        assertEquals("redirect:/ui/books", viewName);
        verify(service, times(1)).delete(id);
    }
}