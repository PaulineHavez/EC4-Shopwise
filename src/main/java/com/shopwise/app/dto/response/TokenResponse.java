package com.shopwise.app.dto.response;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {}
