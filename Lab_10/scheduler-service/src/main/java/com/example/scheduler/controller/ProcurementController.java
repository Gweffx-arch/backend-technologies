package com.example.scheduler.controller;

import com.example.scheduler.entity.ProcurementOrder;
import com.example.scheduler.repository.ProcurementOrderRepository;
import com.example.scheduler.service.ProcurementOrderService;
import com.example.scheduler.service.ProcurementPlanningService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/procurement")
@RequiredArgsConstructor
public class ProcurementController {

    private final ProcurementPlanningService planningService;
    private final ProcurementOrderService orderService;
    private final ProcurementOrderRepository orderRepository;

    public record CreateOrderRequest(Long bookId, int quantity) {
    }

    @GetMapping("/quote/{bookId}")
    public Map<String, Object> getRestockQuote(
            @PathVariable("bookId") Long bookId,
            @RequestParam(name = "copies", defaultValue = "5") int copies) {
        return planningService.calculateRestockQuote(bookId, copies);
    }

    @PostMapping(value = "/orders", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "X-User-Id", defaultValue = "anonymous") String userId,
            @RequestBody CreateOrderRequest request) {
        return orderService.createOrderWithIdempotency(userId, idempotencyKey, request.bookId(), request.quantity());
    }

    @GetMapping("/orders")
    public List<ProcurementOrder> listOrders() {
        return orderRepository.findAll();
    }
}