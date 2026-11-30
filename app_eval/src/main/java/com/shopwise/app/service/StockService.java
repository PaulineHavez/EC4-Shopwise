package com.shopwise.app.service;

import java.util.List;

import com.shopwise.app.dto.request.CreateStockRequest;
import com.shopwise.app.dto.request.UpdateStockRequest;
import com.shopwise.app.dto.response.StockResponse;

public interface StockService {

	public StockResponse create(CreateStockRequest request);

	public StockResponse getById(Long id);

	public List<StockResponse> getAll();

	public StockResponse update(Long id, UpdateStockRequest request);

	public void delete(Long id);

}
