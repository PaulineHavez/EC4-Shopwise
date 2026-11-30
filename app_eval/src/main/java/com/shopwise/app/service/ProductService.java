package com.shopwise.app.service;

import java.util.List;
import java.util.UUID;

import com.shopwise.app.dto.request.CreateProductRequest;
import com.shopwise.app.dto.request.UpdateProductRequest;
import com.shopwise.app.dto.response.ProductResponse;

public interface ProductService {
	
    public ProductResponse create(CreateProductRequest request, String merchantEmail);

    public ProductResponse getById(UUID id);

	public List<ProductResponse> getAll();
    
    public ProductResponse update(UUID id, UpdateProductRequest request);

    public void delete(UUID id);
}
