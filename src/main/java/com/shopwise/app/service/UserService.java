package com.shopwise.app.service;
import com.shopwise.app.dto.request.CreateUserRequest;
import com.shopwise.app.dto.request.UpdateUserRequest;
import com.shopwise.app.dto.response.UserResponse;

import java.util.List;

public interface UserService {

    public UserResponse create(CreateUserRequest request);

    public UserResponse getById(Long id);

    public UserResponse update(Long id, UpdateUserRequest request);

    public List<UserResponse> getAll();

    public void delete(Long id);

}