package com.example.scheduler.port;

import com.example.common.dto.BookAvailabilityDto;

public interface BookAvailabilityPort {
    BookAvailabilityDto checkAvailability(Long bookId);
}