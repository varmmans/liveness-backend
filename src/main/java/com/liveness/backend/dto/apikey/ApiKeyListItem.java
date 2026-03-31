package com.liveness.backend.dto.apikey;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ApiKeyListItem {
    private Long id;
    private String name;
    private String prefix;
    private Instant createdAt;
    private Instant expiresAt;
    private Instant lastUsedAt;
    private boolean revoked;
}
