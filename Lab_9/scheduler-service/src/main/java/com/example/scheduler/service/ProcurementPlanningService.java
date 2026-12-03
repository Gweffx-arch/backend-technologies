package com.example.scheduler.service;

import com.example.common.dto.BookAvailabilityDto;
import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.scheduler.port.BookAvailabilityPort;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProcurementPlanningService {

    private final BookDetailsPort detailsPort;
    private final BookPriceLookupPort priceLookupPort;
    private final BookAvailabilityPort availabilityPort;

    public Map<String, Object> calculateRestockQuote(Long bookId, int requestedCopies) {
        BookDto details = detailsPort.getBookDetails(bookId);
        BookPriceDto priceInfo = priceLookupPort.lookupPrice(bookId);
        BookAvailabilityDto availability = availabilityPort.checkAvailability(bookId);

        BigDecimal totalCost = priceInfo.price().multiply(BigDecimal.valueOf(requestedCopies));

        return Map.of(
                "bookId", details.id(),
                "title", details.title(),
                "author", details.author(),
                "unitPrice", priceInfo.price(),
                "currency", priceInfo.currency(),
                "inStock", availability.available(),
                "currentStock", availability.stockQuantity(),
                "requestedCopies", requestedCopies,
                "estimatedTotalCost", totalCost
        );
    }
}