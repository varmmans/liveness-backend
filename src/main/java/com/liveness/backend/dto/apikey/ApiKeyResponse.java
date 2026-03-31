package com.liveness.backend.dto.apikey;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ApiKeyResponse {
    private Long id;
    private String name;
    /** Raw key — shown only once at creation. Store it securely. */
    private String key;
    private String prefix;
    private Instant createdAt;
    private Instant expiresAt;
}
