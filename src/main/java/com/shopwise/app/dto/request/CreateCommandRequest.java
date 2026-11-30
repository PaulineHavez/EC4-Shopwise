package com.shopwise.app.dto.request;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public class CreateCommandRequest {

	@NotNull
	private Long userId;

	@NotNull
	private Long merchantId;

	@NotEmpty @Valid
	private List<CreateCommandLineItem> lines = new ArrayList<>();

	public CreateCommandRequest() {
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public Long getMerchantId() {
		return merchantId;
	}

	public void setMerchantId(Long merchantId) {
		this.merchantId = merchantId;
	}

	public List<CreateCommandLineItem> getLines() {
		return lines;
	}

	public void setLines(List<CreateCommandLineItem> lines) {
		this.lines = lines;
	}

}
