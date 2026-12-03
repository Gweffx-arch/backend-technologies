package com.example.common.dto;

public record BookAvailabilityDto(
        Long bookId,
        boolean available,
        int stockQuantity
) {
}