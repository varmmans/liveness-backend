package com.liveness.backend.service;

import com.liveness.backend.dto.ChallengeResponse;
import com.liveness.backend.dto.VerifyRequest;
import com.liveness.backend.dto.VerifyResponse;
import com.liveness.backend.model.ChallengeSession;
import com.liveness.backend.repository.ChallengeSessionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChallengeServiceTest {

    @Mock
    private ChallengeSessionRepository repository;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private ChallengeService challengeService;

    @Test
    @SuppressWarnings("null")
    void createChallenge_ShouldReturnValidChallengeAndSaveSession() {
        ChallengeResponse response = challengeService.createChallenge();

        assertNotNull(response);
        assertNotNull(response.getSessionId());
        assertEquals(3, response.getGestureSequence().size());
        assertEquals(5, response.getRemainingAttempts());

        // Ensure all gestures are unique (no duplicates anywhere in the list)
        List<String> gestures = response.getGestureSequence();
        assertEquals(gestures.size(), new HashSet<>(gestures).size(),
                "Gesture sequence must contain unique values");

        verify(repository, times(1)).save(any(ChallengeSession.class));
    }

    @Test
    @SuppressWarnings("null")
    void verifyChallenge_ValidRequest_ShouldReturnSuccessAndToken() {
        String sessionId = UUID.randomUUID().toString();
        List<String> gestures = List.of("BLINK", "SMILE", "TURN_LEFT");

        ChallengeSession session = new ChallengeSession();
        session.setSessionId(sessionId);
        session.setGestureSequence(gestures);
        session.setAttempts(0);
        session.setCompleted(false);

        when(repository.findById(sessionId)).thenReturn(Optional.of(session));
        when(jwtService.generateToken(sessionId)).thenReturn("mock.jwt.token");

        VerifyRequest request = new VerifyRequest();
        request.setSessionId(sessionId);
        request.setCompletedGestures(gestures);
        request.setConfidenceScore(0.95);
        request.setTimestamp(System.currentTimeMillis());

        VerifyResponse response = challengeService.verifyChallenge(request);

        assertTrue(response.isSuccess());
        assertEquals("mock.jwt.token", response.getToken());

        verify(repository, times(1)).delete(session); // deletes upon success
    }

    @Test
    @SuppressWarnings("null")
    void verifyChallenge_SessionNotFound_ShouldThrowException() {
        when(repository.findById(any())).thenReturn(Optional.empty());

        VerifyRequest request = new VerifyRequest();
        request.setSessionId("invalid-id");

        assertThrows(SecurityException.class, () -> challengeService.verifyChallenge(request));
    }

    @Test
    @SuppressWarnings("null")
    void verifyChallenge_MaxAttemptsExceeded_ShouldInvalidateSession() {
        String sessionId = UUID.randomUUID().toString();
        ChallengeSession session = new ChallengeSession();
        session.setSessionId(sessionId);
        session.setAttempts(5);
        session.setCompleted(false);

        when(repository.findById(sessionId)).thenReturn(Optional.of(session));

        VerifyRequest request = new VerifyRequest();
        request.setSessionId(sessionId);

        assertThrows(SecurityException.class, () -> challengeService.verifyChallenge(request));
        verify(repository, times(1)).delete(session);
    }
}
