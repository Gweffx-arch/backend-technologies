package com.example.scheduler.port;

import com.example.common.dto.BookDto;

public interface BookDetailsPort {
    BookDto getBookDetails(Long bookId);
}