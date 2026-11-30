package com.shopwise.app.service;

import java.util.List;

import com.shopwise.app.dto.request.CreateMerchantRequest;
import com.shopwise.app.dto.request.UpdateMerchantRequest;
import com.shopwise.app.dto.response.MerchantResponse;

public interface MerchantService {

	public MerchantResponse create(CreateMerchantRequest request);

	public MerchantResponse getById(Long id);

	public List<MerchantResponse> getAll();

	public MerchantResponse update(Long id, UpdateMerchantRequest request);

	public void delete(Long id);

}
