package com.shopwise.app.service;

import java.util.List;

import com.shopwise.app.dto.request.CreateCommandLineRequest;
import com.shopwise.app.dto.request.UpdateCommandLineRequest;
import com.shopwise.app.dto.response.CommandLineResponse;

public interface CommandLineService {

	public CommandLineResponse create(CreateCommandLineRequest request);

	public CommandLineResponse getById(Long id);

	public List<CommandLineResponse> getAll();

	public CommandLineResponse update(Long id, UpdateCommandLineRequest request);

	public void delete(Long id);

}
