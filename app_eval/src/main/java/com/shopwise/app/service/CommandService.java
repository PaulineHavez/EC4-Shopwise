package com.shopwise.app.service;

import java.util.List;
import java.util.UUID;

import com.shopwise.app.dto.request.CreateCommandRequest;
import com.shopwise.app.dto.request.UpdateCommandRequest;
import com.shopwise.app.dto.response.CommandResponse;

public interface CommandService {

	public CommandResponse create(CreateCommandRequest request, String merchantEmail);

	public CommandResponse getById(UUID id);

	public List<CommandResponse> getAll();

	public CommandResponse update(UUID id, UpdateCommandRequest request);

	public void delete(UUID id);

}
