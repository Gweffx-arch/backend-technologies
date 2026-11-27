package com.example.catalog.mapper;

import com.example.catalog.entity.Book;
import com.example.common.dto.BookDto;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BookMapper {
    BookDto toDto(Book book);
    Book toEntity(BookDto dto);
}