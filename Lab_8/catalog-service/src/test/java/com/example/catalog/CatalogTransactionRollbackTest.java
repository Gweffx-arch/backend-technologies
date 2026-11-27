package com.example.catalog;

import com.example.catalog.service.BookService;
import com.example.common.dto.BookDto;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest
class CatalogTransactionRollbackTest {

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private BookService bookService;

    @Test
    void whenBusinessActionRollsBack_noEventIsPublishedToBroker() {
        clearInvocations(rabbitTemplate);
        BookDto invalidBook = new BookDto(null, "Broken Book", "Author", new BigDecimal("-50.00"));

        assertThrows(IllegalArgumentException.class, () -> bookService.create(invalidBook));

        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void whenUpdatingNonExistentBookFails_noEventIsPublishedToBroker() {
        clearInvocations(rabbitTemplate);
        assertThrows(IllegalArgumentException.class, () -> bookService.updatePrice(9999L, new BigDecimal("100.00")));

        verifyNoInteractions(rabbitTemplate);
    }
}