package com.honjob.service;

import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;
import com.honjob.dto.LoginResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class SocialRegistrationTokenService {

    private static final long EXPIRATION_SECONDS = 600;
    private static final int MAX_PENDING_REGISTRATIONS = 1000;

    private final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, RegistrationInfo> registrations =
            new HashMap<>();

    private record RegistrationInfo(
            SocialUserInfo socialUserInfo,
            String browserToken,
            Instant expiresAt
    ) {
    }

    public synchronized String createToken(
            SocialUserInfo socialUserInfo,
            String browserToken
    ) {
        if (browserToken == null || browserToken.isBlank()) {
            throw invalidToken();
        }

        Instant now = Instant.now();

        registrations.entrySet().removeIf(entry ->
                !entry.getValue().expiresAt().isAfter(now)
        );

        if (registrations.size() >= MAX_PENDING_REGISTRATIONS) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "TOO_MANY_SOCIAL_REGISTRATIONS",
                    "잠시 후 다시 시도해주세요."
            );
        }

        String token = generateToken();

        registrations.put(
                token,
                new RegistrationInfo(
                        socialUserInfo,
                        browserToken,
                        now.plusSeconds(EXPIRATION_SECONDS)
                )
        );

        return token;
    }

    public synchronized LoginResponse completeRegistration(
            String token,
            String browserToken,
            Function<SocialUserInfo, LoginResponse> registrationAction
    ) {
        if (token == null || browserToken == null) {
            throw invalidToken();
        }

        RegistrationInfo registrationInfo =
                registrations.get(token);

        if (registrationInfo == null) {
            throw invalidToken();
        }

        if (!registrationInfo.expiresAt().isAfter(Instant.now())) {
            registrations.remove(token);
            throw invalidToken();
        }

        if (!registrationInfo.browserToken().equals(browserToken)) {
            throw invalidToken();
        }

        LoginResponse response =
                registrationAction.apply(registrationInfo.socialUserInfo());

        registrations.remove(token);

        return response;
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private ApiException invalidToken() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_SOCIAL_REGISTRATION_TOKEN",
                "회원가입 인증 정보가 만료되었거나 유효하지 않습니다."
        );
    }
}