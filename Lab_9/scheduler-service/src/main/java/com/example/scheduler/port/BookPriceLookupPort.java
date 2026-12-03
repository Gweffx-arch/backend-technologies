package com.example.scheduler.port;

import com.example.common.dto.BookPriceDto;

public interface BookPriceLookupPort {
    BookPriceDto lookupPrice(Long bookId);
}