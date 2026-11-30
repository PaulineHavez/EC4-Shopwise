package com.shopwise.app.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.dto.response.StockResponse;
import com.shopwise.app.entity.Product;
import com.shopwise.app.entity.Stock;
import com.shopwise.app.exception.NotFoundException;
import com.shopwise.app.mapper.StockMapper;
import com.shopwise.app.repository.ProductRepository;
import com.shopwise.app.repository.StockRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class StockServiceImpl implements StockService {

    private final StockRepository stockRepository;
    private final ProductRepository productRepository;
    private final StockMapper stockMapper;

    public StockServiceImpl(StockRepository stockRepository, ProductRepository productRepository,
            StockMapper stockMapper) {
        this.stockRepository = stockRepository;
        this.productRepository = productRepository;
        this.stockMapper = stockMapper;
    }

    @Override
    public StockResponse create(CreateStockRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new NotFoundException("Product not found"));

        // A product has exactly one stock, created with the product
        if (product.getStock() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Product " + product.getId() + " already has a stock: update it instead (PUT /api/stocks/"
                            + product.getStock().getId() + ")");
        }

        Stock stock = stockMapper.toEntity(request);
        stock.setProduct(product);

        Stock saved = stockRepository.saveAndFlush(stock); // flush so the timestamps are set in the response
        return stockMapper.toResponse(saved);
    }

    @Override
    public StockResponse getById(UUID id) {
        Stock stock = stockRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stock not found"));
        return stockMapper.toResponse(stock);
    }

    @Override
    public List<StockResponse> getAll() {
        List<Stock> stocks = stockRepository.findAll();
        return stockMapper.toResponseList(stocks);
    }

    @Override
    public StockResponse update(UUID id, UpdateStockRequest request) {
        Stock stock = stockRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Stock not found"));
        stockMapper.updateEntity(request, stock);
        Stock updated = stockRepository.saveAndFlush(stock); // flush so the timestamps are set in the response
        return stockMapper.toResponse(updated);
    }

    @Override
    public void delete(UUID id) {
        if (!stockRepository.existsById(id)) {
            throw new NotFoundException("Stock not found");
        }
        // The stock is mandatory: it is only removed together with its product
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A product's stock cannot be deleted: set its quantity to 0 instead");
    }

}
