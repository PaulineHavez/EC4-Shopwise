package com.shopwise.app.service;

import java.util.List;

import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;

public interface CommandService {

	public CommandResponse create(CreateCommandRequest request, String merchantEmail);

	public CommandResponse getById(Long id);

	public List<CommandResponse> getAll();

	public CommandResponse update(Long id, UpdateCommandRequest request);

	public void delete(Long id);

}
