package com.example.scheduler.adapter.http;

import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

@HttpExchange("/api/books")
public interface CatalogHttpExchangeClient {

    @GetExchange("/{id}")
    BookDto getDetails(@PathVariable("id") Long id);

    @GetExchange("/{id}/price")
    BookPriceDto getPrice(@PathVariable("id") Long id);

    @GetExchange("/{id}/availability")
    BookAvailabilityDto getAvailability(@PathVariable("id") Long id);
}