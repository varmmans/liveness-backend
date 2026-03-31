package com.liveness.backend.service;

import com.liveness.backend.dto.apikey.ApiKeyListItem;
import com.liveness.backend.dto.apikey.ApiKeyResponse;
import com.liveness.backend.dto.apikey.CreateApiKeyRequest;
import com.liveness.backend.model.ApiKey;
import com.liveness.backend.model.User;
import com.liveness.backend.repository.ApiKeyRepository;
import com.liveness.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;

    @Value("${api-key.expiration-days:90}")
    private int expirationDays;

    @Value("${api-key.cache-ttl-seconds:300}")
    private long cacheTtlSeconds;

    private static final String CACHE_PREFIX = "apikey:";
    private static final String CACHE_INVALID = "INVALID";

    @Transactional
    @SuppressWarnings("null")
    public ApiKeyResponse createApiKey(@NonNull Long userId, CreateApiKeyRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new SecurityException("User not found"));

        String rawKey = "lv_" + generateSecureRandom(40);
        String prefix = rawKey.substring(0, 10) + "...";
        String keyHash = hashKey(rawKey);

        ApiKey apiKey = ApiKey.builder()
                .name(request.getName())
                .keyHash(keyHash)
                .prefix(prefix)
                .user(user)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plus(expirationDays, ChronoUnit.DAYS))
                .build();

        apiKey = apiKeyRepository.save(apiKey);
        log.info("Created API key '{}' for user {}", request.getName(), userId);

        return ApiKeyResponse.builder()
                .id(apiKey.getId())
                .name(apiKey.getName())
                .key(rawKey)
                .prefix(apiKey.getPrefix())
                .createdAt(apiKey.getCreatedAt())
                .expiresAt(apiKey.getExpiresAt())
                .build();
    }

    @Transactional(readOnly = true)
    public List<ApiKeyListItem> listApiKeys(@NonNull Long userId) {
        return apiKeyRepository.findByUser_IdOrderByCreatedAtDesc(userId)
                .stream()
                .map(k -> ApiKeyListItem.builder()
                        .id(k.getId())
                        .name(k.getName())
                        .prefix(k.getPrefix())
                        .createdAt(k.getCreatedAt())
                        .expiresAt(k.getExpiresAt())
                        .lastUsedAt(k.getLastUsedAt())
                        .revoked(k.getRevokedAt() != null)
                        .build())
                .toList();
    }

    @Transactional
    public void revokeApiKey(Long keyId, Long userId) {
        ApiKey key = apiKeyRepository.findByIdAndUser_Id(keyId, userId)
                .orElseThrow(() -> new SecurityException("API key not found or not owned by user"));

        if (key.getRevokedAt() != null) {
            throw new IllegalArgumentException("API key is already revoked");
        }

        key.setRevokedAt(Instant.now());
        apiKeyRepository.save(key);

        // Invalidate Redis cache immediately
        redisTemplate.delete(CACHE_PREFIX + key.getKeyHash());
        log.info("Revoked API key {} for user {}", keyId, userId);
    }

    @Transactional
    public Optional<Long> validateApiKey(String rawKey) {
        String keyHash = hashKey(rawKey);
        String cacheKey = CACHE_PREFIX + keyHash;

        // Check Redis cache first
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (CACHE_INVALID.equals(cached)) {
            return Optional.empty();
        }
        if (cached != null) {
            return Optional.of(Long.parseLong(cached));
        }

        // Cache miss — query MySQL
        Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByKeyHash(keyHash);
        if (apiKeyOpt.isEmpty()) {
            redisTemplate.opsForValue().set(cacheKey, CACHE_INVALID, cacheTtlSeconds, TimeUnit.SECONDS);
            return Optional.empty();
        }

        ApiKey apiKey = apiKeyOpt.get();

        if (apiKey.getRevokedAt() != null || Instant.now().isAfter(apiKey.getExpiresAt())) {
            redisTemplate.opsForValue().set(cacheKey, CACHE_INVALID, cacheTtlSeconds, TimeUnit.SECONDS);
            return Optional.empty();
        }

        Long userId = apiKey.getUser().getId();

        // Cache the userId (debounced lastUsedAt update — only if older than 1 min)
        if (apiKey.getLastUsedAt() == null ||
                apiKey.getLastUsedAt().isBefore(Instant.now().minus(1, ChronoUnit.MINUTES))) {
            apiKeyRepository.updateLastUsedAt(apiKey.getId(), Instant.now());
        }

        redisTemplate.opsForValue().set(cacheKey, Objects.requireNonNull(String.valueOf(userId)), cacheTtlSeconds, TimeUnit.SECONDS);
        return Optional.of(userId);
    }

    private String hashKey(String rawKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawKey.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String generateSecureRandom(int length) {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, length);
    }
}
