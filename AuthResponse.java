package com.taamsha.dto.response;

import com.taamsha.model.enums.UserRole;

import java.util.UUID;

public final class AuthResponse {

    private AuthResponse() {}

    public record TokenPair(
            String accessToken,
            String refreshToken,
            long   expiresInMs,
            UserProfile user
    ) {}

    public record UserProfile(
            UUID   id,
            String username,
            String email,
            String fullName,
            UserRole role,
            String village,
            String district
    ) {}
}
