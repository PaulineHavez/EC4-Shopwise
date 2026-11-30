package com.shopwise.app.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class UpdateCommandRequest {

	@NotNull @Positive
	private BigDecimal total;

	public UpdateCommandRequest() {
	}

	public BigDecimal getTotal() {
		return total;
	}

	public void setTotal(BigDecimal total) {
		this.total = total;
	}

}
