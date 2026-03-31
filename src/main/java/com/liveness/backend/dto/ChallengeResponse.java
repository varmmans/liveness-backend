package com.liveness.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChallengeResponse {
    private String sessionId;
    private List<String> gestureSequence;
    private int remainingAttempts;
    private long expiresIn;
}
