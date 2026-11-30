package com.shopwise.app.dto.request;

import java.math.BigDecimal;

import com.shopwise.app.entity.Transaction.PaymentMethod;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class CreateTransactionRequest {

	@NotNull
	private Long commandId;

	@NotNull
	private Long userId;

	@NotNull @Positive
	private BigDecimal total;

	@NotNull
	private PaymentMethod paymentMethod;

	public CreateTransactionRequest() {
	}

	public Long getCommandId() {
		return commandId;
	}

	public void setCommandId(Long commandId) {
		this.commandId = commandId;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public void setTotal(BigDecimal total) {
		this.total = total;
	}

	public PaymentMethod getPaymentMethod() {
		return paymentMethod;
	}

	public void setPaymentMethod(PaymentMethod paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

}
