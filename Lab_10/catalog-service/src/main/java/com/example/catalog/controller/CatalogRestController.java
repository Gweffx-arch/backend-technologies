package com.example.catalog.controller;

import com.example.catalog.service.CatalogDataService;
import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class CatalogRestController {

    private final CatalogDataService dataService;

    @GetMapping("/{id}")
    public BookDto getDetails(@PathVariable Long id) {
        try {
            return dataService.getBookDetails(id);
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @GetMapping("/{id}/price")
    public BookPriceDto getPrice(@PathVariable Long id) {
        try {
            return dataService.getBookPrice(id);
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }

    @GetMapping("/{id}/availability")
    public BookAvailabilityDto getAvailability(@PathVariable Long id) {
        try {
            return dataService.checkAvailability(id);
        } catch (NoSuchElementException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
    }
}