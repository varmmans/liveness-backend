package com.liveness.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class VerifyResponse {
    private boolean success;
    private String token;

    @JsonProperty("expires_in")
    private long expiresIn;
}
