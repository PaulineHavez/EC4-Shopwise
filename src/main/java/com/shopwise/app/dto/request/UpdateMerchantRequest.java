package com.shopwise.app.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UpdateMerchantRequest {

	@NotBlank @Size(max = 300)
	private String headquartersAddress;

	@Size(max = 100)
	private String siretNumber;

	public UpdateMerchantRequest() {
	}

	public String getHeadquartersAddress() {
		return headquartersAddress;
	}

	public void setHeadquartersAddress(String headquartersAddress) {
		this.headquartersAddress = headquartersAddress;
	}

	public String getSiretNumber() {
		return siretNumber;
	}

	public void setSiretNumber(String siretNumber) {
		this.siretNumber = siretNumber;
	}

}
