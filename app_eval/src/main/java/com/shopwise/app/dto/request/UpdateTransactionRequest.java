package com.shopwise.app.dto.request;

import com.shopwise.app.entity.Transaction.Status;

import jakarta.validation.constraints.NotNull;

public class UpdateTransactionRequest {

	@NotNull
	private Status status;

	public UpdateTransactionRequest() {
	}

	public Status getStatus() {
		return status;
	}

	public void setStatus(Status status) {
		this.status = status;
	}

}
