package com.shopwise.app.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreateCommandLineItem {

	@NotNull(message = "productId is required")
	private Long productId;

	@NotNull(message = "quantity is required")
	@Positive(message = "quantity must be greater than 0")
	private Integer quantity;

	public CreateCommandLineItem() {
	}

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

}
