package com.honjob.service;

import com.honjob.exception.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class GoogleNonceService {

    private static final long NONCE_EXPIRATION_SECONDS = 300;
    private static final int MAX_PENDING_NONCES = 1000;

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, NonceInfo> nonces = new HashMap<>();

    private static final Logger log =
            LoggerFactory.getLogger(GoogleNonceService.class);

    private record NonceInfo(
            String browserToken,
            Instant expiresAt
    ) {
    }

    public record NonceResponse(
            String nonce,
            String browserToken
    ) {
    }

    public synchronized NonceResponse createNonce() {
        Instant now = Instant.now();

        nonces.entrySet().removeIf(entry ->
                !entry.getValue().expiresAt().isAfter(now)
        );

        if (nonces.size() >= MAX_PENDING_NONCES) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "TOO_MANY_GOOGLE_REQUESTS",
                    "잠시 후 다시 시도해주세요."
            );
        }

        String nonce = generateToken();
        String browserToken = generateToken();

        nonces.put(
                nonce,
                new NonceInfo(
                        browserToken,
                        now.plusSeconds(NONCE_EXPIRATION_SECONDS)
                )
        );

        return new NonceResponse(nonce, browserToken);
    }

    public synchronized void validateAndConsume(
            String nonce,
            String browserToken
    ) {
        if (nonce == null || browserToken == null) {
            log.warn("Google nonce validation failed: missing value");
            throw invalidNonce();
        }

        NonceInfo nonceInfo = nonces.get(nonce);

        if (nonceInfo == null) {
            log.warn("Google nonce validation failed: nonce not found");
            throw invalidNonce();
        }

        if (!nonceInfo.expiresAt().isAfter(Instant.now())) {
            nonces.remove(nonce);

            log.warn("Google nonce validation failed: expired");
            throw invalidNonce();
        }

        if (!nonceInfo.browserToken().equals(browserToken)) {
            log.warn("Google nonce validation failed: browser token mismatch");
            throw invalidNonce();
        }

        nonces.remove(nonce);
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private ApiException invalidNonce() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_GOOGLE_NONCE",
                "Google 인증 요청이 만료되었거나 유효하지 않습니다."
        );
    }
}