package com.shopwise.app.service;

import java.util.List;

import com.shopwise.app.dto.request.CreateTransactionRequest;
import com.shopwise.app.dto.request.UpdateTransactionRequest;
import com.shopwise.app.dto.response.TransactionResponse;

public interface TransactionService {

	public TransactionResponse create(CreateTransactionRequest request);

	public TransactionResponse getById(Long id);

	public List<TransactionResponse> getAll();

	public TransactionResponse update(Long id, UpdateTransactionRequest request);

	public void delete(Long id);

}
