package com.liveness.backend.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponse {
    private Long userId;
    private String username;
    private String token;
    private final String tokenType = "Bearer";
    private final long expiresIn = 86400; // 24 hours in seconds
}
