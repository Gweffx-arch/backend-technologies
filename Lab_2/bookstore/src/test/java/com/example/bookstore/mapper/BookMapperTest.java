package com.example.bookstore.mapper;

import com.example.bookstore.dto.BookDto;
import com.example.bookstore.entity.Book;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class BookMapperTest {

    private final BookMapper mapper = Mappers.getMapper(BookMapper.class);

    @Test
    void toDto_validEntity_returnsMappedDto() {
        Book book = Book.builder()
                .id(1L)
                .title("Dune")
                .author("Frank Herbert")
                .price(BigDecimal.valueOf(450))
                .build();

        BookDto dto = mapper.toDto(book);

        assertNotNull(dto);
        assertEquals(1L, dto.id());
        assertEquals("Dune", dto.title());
        assertEquals("Frank Herbert", dto.author());
        assertEquals(BigDecimal.valueOf(450), dto.price());
    }

    @Test
    void toDto_nullEntity_returnsNull() {
        assertNull(mapper.toDto(null));
    }

    @Test
    void toEntity_validDto_returnsMappedEntity() {
        BookDto dto = new BookDto(2L, "1984", "George Orwell", BigDecimal.valueOf(320));

        Book entity = mapper.toEntity(dto);

        assertNotNull(entity);
        assertEquals(2L, entity.getId());
        assertEquals("1984", entity.getTitle());
        assertEquals("George Orwell", entity.getAuthor());
        assertEquals(BigDecimal.valueOf(320), entity.getPrice());
    }

    @Test
    void toEntity_nullDto_returnsNull() {
        assertNull(mapper.toEntity(null));
    }

    @Test
    void updateEntityFromDto_validDto_updatesExistingEntityFields() {
        Book existing = Book.builder()
                .id(3L)
                .title("Old Title")
                .author("Old Author")
                .price(BigDecimal.valueOf(100))
                .build();
        BookDto updateDto = new BookDto(3L, "New Title", "New Author", BigDecimal.valueOf(250));

        mapper.updateEntityFromDto(updateDto, existing);

        assertEquals(3L, existing.getId());
        assertEquals("New Title", existing.getTitle());
        assertEquals("New Author", existing.getAuthor());
        assertEquals(BigDecimal.valueOf(250), existing.getPrice());
    }
}