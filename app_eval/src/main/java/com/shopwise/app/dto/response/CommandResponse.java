package com.shopwise.app.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CommandResponse {

	private UUID id;
	private LocalDateTime createdAt;
	private BigDecimal total;
	private UUID userId;
	private UUID merchantId;
	private List<CommandLineResponse> lines = new ArrayList<>();

	public CommandResponse() {
	}

	public List<CommandLineResponse> getLines() {
		return lines;
	}

	public void setLines(List<CommandLineResponse> lines) {
		this.lines = lines;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public void setTotal(BigDecimal total) {
		this.total = total;
	}

	public UUID getUserId() {
		return userId;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public UUID getMerchantId() {
		return merchantId;
	}

	public void setMerchantId(UUID merchantId) {
		this.merchantId = merchantId;
	}

}
