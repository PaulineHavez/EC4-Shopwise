package com.shopwise.app.dto.request;

import java.math.BigDecimal;

import com.shopwise.app.entity.Product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public class CreateProductRequest {

	@NotBlank(message = "Product name is required")
	@Size(max = 100, message = "Product name must be at most 100 characters")
	private String name;
	
	@Size(max = 500, message = "Description must be at most 500 characters")
	private String description;

	@NotNull(message = "Price is required")
	@Positive(message = "Price must be greater than 0")
	private BigDecimal price;

	/** Optional: defaults to DISPONIBLE when omitted. */
	private Product.Status status;

	/** Required: initial quantity in stock (a product cannot exist without stock). */
	@NotNull(message = "Stock is required")
	@PositiveOrZero(message = "Stock must be greater than or equal to 0")
	private Integer stock;

	public CreateProductRequest() {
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

	public Integer getStock() {
		return stock;
	}

	public void setStock(Integer stock) {
		this.stock = stock;
	}
}
