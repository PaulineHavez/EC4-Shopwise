package com.shopwise.app.dto.request;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class CreateCommandRequest {

	@NotNull(message = "userId is required (id of the customer who buys)")
	private UUID userId;

	@NotEmpty(message = "A sale must contain at least one line") @Valid
	private List<CreateCommandLineItem> lines = new ArrayList<>();

	public CreateCommandRequest() {
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public List<CreateCommandLineItem> getLines() {
		return lines;
	}

	public void setLines(List<CreateCommandLineItem> lines) {
		this.lines = lines;
	}

}
