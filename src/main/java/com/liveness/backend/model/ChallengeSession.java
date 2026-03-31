package com.liveness.backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@RedisHash("ChallengeSession")
public class ChallengeSession {

    @Id
    private String sessionId;

    // Stored as JSON string or List implicitly via Jackson
    private List<String> gestureSequence;

    @Builder.Default
    private Integer attempts = 0;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Boolean completed = false;

    private Double confidenceScore;

    @TimeToLive
    @Builder.Default
    private Long ttl = 120L; // 120 seconds
}
