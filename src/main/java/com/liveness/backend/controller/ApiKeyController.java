package com.liveness.backend.controller;

import com.liveness.backend.dto.apikey.ApiKeyListItem;
import com.liveness.backend.dto.apikey.ApiKeyResponse;
import com.liveness.backend.dto.apikey.CreateApiKeyRequest;
import com.liveness.backend.service.ApiKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    /**
     * Crea una nueva API Key. Requiere sesión JWT (Bearer token).
     * La key en texto plano se muestra UNA SOLA VEZ en la respuesta.
     */
    @PostMapping
    public ResponseEntity<ApiKeyResponse> createApiKey(
            @AuthenticationPrincipal @NonNull Long userId,
            @Valid @RequestBody CreateApiKeyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(apiKeyService.createApiKey(userId, request));
    }

    /**
     * Lista todas las API Keys del usuario autenticado.
     * Nunca expone la key en texto plano, solo el prefijo.
     */
    @GetMapping
    public ResponseEntity<List<ApiKeyListItem>> listApiKeys(
            @AuthenticationPrincipal @NonNull Long userId) {
        return ResponseEntity.ok(apiKeyService.listApiKeys(userId));
    }

    /**
     * Revoca una API Key por ID. Solo el dueño puede revocarla.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> revokeApiKey(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long id) {
        apiKeyService.revokeApiKey(id, userId);
        return ResponseEntity.noContent().build();
    }
}
