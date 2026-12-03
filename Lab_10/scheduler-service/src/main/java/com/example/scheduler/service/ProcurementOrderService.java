package com.example.scheduler.service;

import com.example.common.dto.BookDto;
import com.example.common.dto.BookPriceDto;
import com.example.scheduler.entity.IdempotencyRecord;
import com.example.scheduler.entity.ProcurementOrder;
import com.example.scheduler.port.BookDetailsPort;
import com.example.scheduler.port.BookPriceLookupPort;
import com.example.scheduler.repository.IdempotencyRecordRepository;
import com.example.scheduler.repository.ProcurementOrderRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcurementOrderService {

    private final BookDetailsPort detailsPort;
    private final BookPriceLookupPort priceLookupPort;
    private final ProcurementOrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public ResponseEntity<String> createOrderWithIdempotency(
            String userId,
            String idempotencyKey,
            Long bookId,
            int quantity) {

        String effectiveUser = (userId == null || userId.isBlank()) ? "anonymous" : userId.trim();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<IdempotencyRecord> existing = idempotencyRepository
                    .findByUserIdAndIdempotencyKey(effectiveUser, idempotencyKey.trim());
            if (existing.isPresent()) {
                IdempotencyRecord record = existing.get();
                log.info("Returning cached idempotent response for user='{}', key='{}'", effectiveUser, idempotencyKey);
                return ResponseEntity.status(record.getHttpStatus()).body(record.getResponseBody());
            }
        }

        BookDto details = detailsPort.getBookDetails(bookId);
        BookPriceDto priceInfo = priceLookupPort.lookupPrice(bookId);
        BigDecimal totalCost = priceInfo.price().multiply(BigDecimal.valueOf(quantity));

        ProcurementOrder savedOrder = orderRepository.save(ProcurementOrder.builder()
                .userId(effectiveUser)
                .bookId(bookId)
                .bookTitle(details.title())
                .quantity(quantity)
                .totalCost(totalCost)
                .createdAt(Instant.now())
                .build());

        String jsonResponse = serializeOrder(savedOrder);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyRepository.save(IdempotencyRecord.builder()
                    .userId(effectiveUser)
                    .idempotencyKey(idempotencyKey.trim())
                    .httpStatus(HttpStatus.CREATED.value())
                    .responseBody(jsonResponse)
                    .createdAt(Instant.now())
                    .build());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(jsonResponse);
    }

    private String serializeOrder(ProcurementOrder order) {
        try {
            return objectMapper.writeValueAsString(order);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize order response", e);
        }
    }
}