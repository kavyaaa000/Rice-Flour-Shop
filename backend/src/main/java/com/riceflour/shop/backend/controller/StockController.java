package com.riceflour.shop.backend.controller;

import com.riceflour.shop.backend.entity.Stock;
import com.riceflour.shop.backend.service.StockService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * Public, read-only endpoint so customers can see how many rice flour
 * packets are currently available before ordering.
 */
@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping("/public")
    public ResponseEntity<?> getPublicStock() {
        Stock stock = stockService.getOrCreateStock();
        Map<String, Object> response = new HashMap<>();
        response.put("availableQuantity", stock.getAvailableQuantity());
        response.put("inStock", stock.getAvailableQuantity() > 0);
        return ResponseEntity.ok(response);
    }
}
