package com.shopwise.app.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

import com.shopwise.app.entity.User;

public record RegisterResponse(
        UUID id,
        String email,
        User.Role role,
        LocalDateTime createdAt
) {}
