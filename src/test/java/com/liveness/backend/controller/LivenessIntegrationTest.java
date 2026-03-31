package com.liveness.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.liveness.backend.dto.ChallengeResponse;
import com.liveness.backend.dto.VerifyRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class LivenessIntegrationTest {

        @Container
        @SuppressWarnings("resource")
        static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
                        .withExposedPorts(6379);

        @DynamicPropertySource
        static void redisProperties(DynamicPropertyRegistry registry) {
                registry.add("spring.data.redis.host", redis::getHost);
                registry.add("spring.data.redis.port", redis::getFirstMappedPort);
        }

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Test
        @SuppressWarnings("null")
        void completeLivenessFlow_ShouldSucceed() throws Exception {
                // 1. Generate Challenge
                MvcResult challengeResult = mockMvc.perform(post("/api/liveness/challenge")
                                .contentType(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.sessionId").exists())
                                .andExpect(jsonPath("$.gestureSequence").isArray())
                                .andExpect(jsonPath("$.remainingAttempts").value(5))
                                .andExpect(jsonPath("$.expiresIn").value(120000))
                                .andReturn();

                String responseBody = challengeResult.getResponse().getContentAsString();
                ChallengeResponse challengeResponse = objectMapper.readValue(responseBody, ChallengeResponse.class);

                // 2. Verify with correct gestures and good confidence
                VerifyRequest verifyRequest = new VerifyRequest();
                verifyRequest.setSessionId(challengeResponse.getSessionId());
                verifyRequest.setCompletedGestures(challengeResponse.getGestureSequence());
                verifyRequest.setConfidenceScore(0.92);
                verifyRequest.setTimestamp(System.currentTimeMillis());

                mockMvc.perform(post("/api/liveness/verify")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(verifyRequest)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.success").value(true))
                                .andExpect(jsonPath("$.token").exists())
                                .andExpect(jsonPath("$.expires_in").value(300));
        }

        @Test
        @SuppressWarnings("null")
        void verifyChallenge_WithInvalidGestures_ShouldReturnUnauthorized() throws Exception {
                // 1. Generate Challenge
                MvcResult challengeResult = mockMvc.perform(post("/api/liveness/challenge")
                                .contentType(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andReturn();

                String responseBody = challengeResult.getResponse().getContentAsString();
                ChallengeResponse challengeResponse = objectMapper.readValue(responseBody, ChallengeResponse.class);

                // 2. Verify with wrong gestures
                VerifyRequest verifyRequest = new VerifyRequest();
                verifyRequest.setSessionId(challengeResponse.getSessionId());
                verifyRequest.setCompletedGestures(List.of("BLINK", "BLINK", "BLINK")); // Extremely likely to be wrong
                verifyRequest.setConfidenceScore(0.92);
                verifyRequest.setTimestamp(System.currentTimeMillis());

                mockMvc.perform(post("/api/liveness/verify")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(verifyRequest)))
                                .andExpect(status().isUnauthorized()) // 401
                                .andExpect(jsonPath("$.message").value("Gesture sequence mismatch"));
        }
}
