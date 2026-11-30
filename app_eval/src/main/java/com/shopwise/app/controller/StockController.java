package com.shopwise.app.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.dto.response.StockResponse;
import com.shopwise.app.service.StockService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @PostMapping
    public ResponseEntity<StockResponse> create(@Valid @RequestBody CreateStockRequest request) {
        StockResponse response = stockService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockResponse> getById(@PathVariable UUID id) {
        StockResponse response = stockService.getById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<StockResponse>> getAll() {
        List<StockResponse> stocks = stockService.getAll();
        return ResponseEntity.ok(stocks);
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @PutMapping("/{id}")
    public ResponseEntity<StockResponse> update(@PathVariable UUID id,
            @Valid @RequestBody UpdateStockRequest request) {
        StockResponse response = stockService.update(id, request);
        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasRole('MERCHANT')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        stockService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
