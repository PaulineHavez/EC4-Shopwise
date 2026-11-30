package com.shopwise.app.dto.response;

import java.time.LocalDateTime;

import com.shopwise.app.entity.User;

public record RegisterResponse(
        Long id,
        String email,
        User.Role role,
        LocalDateTime createdAt
) {}
