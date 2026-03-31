package com.liveness.backend.controller;

import com.liveness.backend.dto.ChallengeResponse;
import com.liveness.backend.dto.VerifyRequest;
import com.liveness.backend.dto.VerifyResponse;
import com.liveness.backend.service.ChallengeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/liveness")
@RequiredArgsConstructor
public class ChallengeController {

    private final ChallengeService challengeService;

    @PostMapping("/challenge")
    public ResponseEntity<ChallengeResponse> generateChallenge() {
        return ResponseEntity.ok(challengeService.createChallenge());
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyResponse> verifyChallenge(@Valid @RequestBody VerifyRequest request) {
        return ResponseEntity.ok(challengeService.verifyChallenge(request));
    }
}
