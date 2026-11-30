package com.shopwise.app.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public class CommandLineResponse {

	private UUID id;
	private UUID commandId;
	private UUID productId;
	private Integer quantity;
	private BigDecimal productPrice;

	public CommandLineResponse() {
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getCommandId() {
		return commandId;
	}

	public void setCommandId(UUID commandId) {
		this.commandId = commandId;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getProductPrice() {
		return productPrice;
	}

	public void setProductPrice(BigDecimal productPrice) {
		this.productPrice = productPrice;
	}

}
