package com.shopwise.app.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.shopwise.app.entity.Product;

public class ProductResponse {

	private UUID id;
	private String name;
	private String description;
	private BigDecimal price;
	private Product.Status status;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	private UUID merchantId;
	private Integer stock;

	public UUID getMerchantId() {
		return merchantId;
	}

	public void setMerchantId(UUID merchantId) {
		this.merchantId = merchantId;
	}

	public ProductResponse() {
	}
	
	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getPrice() {
		return price;
	}
	
	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public Product.Status getStatus() {
		return status;
	}

	public void setStatus(Product.Status status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public Integer getStock() {
		return stock;
	}

	public void setStock(Integer stock) {
		this.stock = stock;
	}

}
