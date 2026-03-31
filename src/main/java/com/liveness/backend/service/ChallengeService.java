package com.liveness.backend.service;

import com.liveness.backend.dto.ChallengeResponse;
import com.liveness.backend.dto.VerifyRequest;
import com.liveness.backend.dto.VerifyResponse;
import com.liveness.backend.model.ChallengeSession;
import com.liveness.backend.model.Gesture;
import com.liveness.backend.repository.ChallengeSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChallengeService {

    private final ChallengeSessionRepository repository;
    private final JwtService jwtService;

    private static final int GESTURE_COUNT = 3;
    private static final int MAX_ATTEMPTS = 5;
    private static final long SESSION_TTL_MS = 120000;
    private static final double MIN_CONFIDENCE = 0.85;

    public ChallengeResponse createChallenge() {
        String sessionId = UUID.randomUUID().toString();
        List<String> gestures = generateUniqueGestures();

        ChallengeSession session = ChallengeSession.builder()
                .sessionId(sessionId)
                .gestureSequence(gestures)
                .attempts(0)
                .createdAt(Instant.now())
                .completed(false)
                .ttl(SESSION_TTL_MS / 1000)
                .build();

        repository.save(Objects.requireNonNull(session));
        log.info("Created challenge session {}", sessionId);

        return new ChallengeResponse(sessionId, gestures, MAX_ATTEMPTS, SESSION_TTL_MS);
    }

    public VerifyResponse verifyChallenge(VerifyRequest request) {
        ChallengeSession session = repository.findById(Objects.requireNonNull(request.getSessionId()))
                .orElseThrow(() -> new SecurityException("Session not found or expired"));

        if (Boolean.TRUE.equals(session.getCompleted())) {
            throw new SecurityException("Session already completed");
        }

        if (session.getAttempts() >= MAX_ATTEMPTS) {
            repository.delete(session);
            throw new SecurityException("Maximum attempts reached. Session invalidated.");
        }

        // Increment attempts
        session.setAttempts(session.getAttempts() + 1);
        repository.save(session);

        // Validation
        if (request.getConfidenceScore() < MIN_CONFIDENCE) {
            throw new SecurityException("Confidence score too low");
        }

        if (!session.getGestureSequence().equals(request.getCompletedGestures())) {
            throw new SecurityException("Gesture sequence mismatch");
        }

        // Success
        session.setCompleted(true);
        session.setConfidenceScore(request.getConfidenceScore());
        repository.save(session);

        String token = jwtService.generateToken(session.getSessionId());
        log.info("Successfully verified session {}", session.getSessionId());

        // Clean up immediately after successful issuance
        repository.delete(session);

        return new VerifyResponse(true, token, 300);
    }

    /*
     * private List<String> generateUniqueGestures() {
     * List<String> sequence = new ArrayList<>();
     * Gesture[] allGestures = Gesture.values();
     * 
     * Gesture lastGesture = null;
     * for (int i = 0; i < GESTURE_COUNT; i++) {
     * Gesture nextGesture;
     * do {
     * nextGesture = allGestures[random.nextInt(allGestures.length)];
     * } while (nextGesture == lastGesture);
     * 
     * sequence.add(nextGesture.name());
     * lastGesture = nextGesture;
     * }
     * return sequence;
     * }
     */

    private List<String> generateUniqueGestures() {
        List<String> allGestureNames = new ArrayList<>();
        for (Gesture g : Gesture.values()) {
            allGestureNames.add(g.name());
        }

        // Validar que hay suficientes gestos
        if (GESTURE_COUNT > allGestureNames.size()) {
            throw new IllegalStateException("Not enough unique gestures available");
        }

        // Barajar y tomar los primeros N como lista independiente (no vista)
        Collections.shuffle(allGestureNames);
        return new ArrayList<>(allGestureNames.subList(0, GESTURE_COUNT));
    }
}
