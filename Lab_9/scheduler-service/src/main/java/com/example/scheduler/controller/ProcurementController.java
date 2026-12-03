package com.example.scheduler.controller;

import com.example.scheduler.service.ProcurementPlanningService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/procurement")
@RequiredArgsConstructor
public class ProcurementController {

    private final ProcurementPlanningService planningService;

    @GetMapping("/quote/{bookId}")
    public Map<String, Object> getRestockQuote(
            @PathVariable Long bookId,
            @RequestParam(defaultValue = "5") int copies) {
        return planningService.calculateRestockQuote(bookId, copies);
    }
}