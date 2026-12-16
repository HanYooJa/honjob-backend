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
public class NaverStateService {

    private static final long STATE_EXPIRATION_SECONDS = 300;
    private static final int MAX_PENDING_STATES = 1000;

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, StateInfo> states = new HashMap<>();

    private static final Logger log =
            LoggerFactory.getLogger(NaverStateService.class);

    private record StateInfo(
            String browserToken,
            Instant expiresAt
    ) {
    }

    public record StateResponse(
            String state,
            String browserToken
    ) {
    }

    public synchronized StateResponse createState() {
        Instant now = Instant.now();

        states.entrySet().removeIf(entry ->
                !entry.getValue().expiresAt().isAfter(now)
        );

        if (states.size() >= MAX_PENDING_STATES) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "TOO_MANY_NAVER_REQUESTS",
                    "잠시 후 다시 시도해주세요."
            );
        }

        String state = generateToken();
        String browserToken = generateToken();

        states.put(
                state,
                new StateInfo(
                        browserToken,
                        now.plusSeconds(STATE_EXPIRATION_SECONDS)
                )
        );

        return new StateResponse(state, browserToken);
    }

    public synchronized void validateAndConsume(
            String state,
            String browserToken
    ) {
        if (state == null || state.isBlank()
                || browserToken == null || browserToken.isBlank()) {
            log.warn("Naver state validation failed: missing value");
            throw invalidState();
        }

        StateInfo stateInfo = states.get(state);

        if (stateInfo == null) {
            log.warn("Naver state validation failed: state not found");
            throw invalidState();
        }

        if (!stateInfo.expiresAt().isAfter(Instant.now())) {
            states.remove(state);
            log.warn("Naver state validation failed: expired");
            throw invalidState();
        }

        if (!stateInfo.browserToken().equals(browserToken)) {
            log.warn("Naver state validation failed: browser token mismatch");
            throw invalidState();
        }

        states.remove(state);
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private ApiException invalidState() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_STATE",
                "네이버 인증 요청이 만료되었거나 유효하지 않습니다."
        );
    }
}