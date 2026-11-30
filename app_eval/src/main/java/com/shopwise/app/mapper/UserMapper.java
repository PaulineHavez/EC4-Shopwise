package com.shopwise.app.mapper;

import com.shopwise.app.dto.request.CreateUserRequest;
import com.shopwise.app.dto.request.UpdateUserRequest;
import com.shopwise.app.dto.response.UserResponse;
import org.mapstruct.Mapper;
import com.shopwise.app.entity.User;
import org.mapstruct.MappingTarget;

import java.util.List;

@Mapper(componentModel = "Spring")
public interface UserMapper {

    User toEntity(CreateUserRequest dto);

    void updateEntity(UpdateUserRequest deto, @MappingTarget User entity);

    UserResponse toResponse(User user);

    List<UserResponse> toResponseList(List<User> users);

}
