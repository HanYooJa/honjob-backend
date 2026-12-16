package com.honjob.service;

import com.honjob.dto.GoogleUserInfo;
import com.honjob.exception.ApiException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class GoogleAuthService {

    private final JwtDecoder googleJwtDecoder;
    private final GoogleNonceService googleNonceService;

    public GoogleAuthService(
            @Qualifier("googleJwtDecoder")
            JwtDecoder googleJwtDecoder,
            GoogleNonceService googleNonceService
    ) {
        this.googleJwtDecoder = googleJwtDecoder;
        this.googleNonceService = googleNonceService;
    }

    public GoogleUserInfo verifyIdToken(
            String idToken,
            String browserToken
    ) {

        if (idToken == null || idToken.isBlank()) {
            throw invalidToken();
        }

        Jwt jwt;

        try {
            jwt = googleJwtDecoder.decode(idToken);

        } catch (RestClientException e) {
            throw googleConnectionError();

        } catch (JwtException e) {

            Throwable cause = e.getCause();

            while (cause != null) {
                if (cause instanceof RestClientException) {
                    throw googleConnectionError();
                }

                cause = cause.getCause();
            }

            throw invalidToken();

        } catch (IllegalArgumentException e) {
            throw invalidToken();
        }

        String providerUserId = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String name = jwt.getClaimAsString("name");
        Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");

        if (jwt.getExpiresAt() == null
                || jwt.getIssuedAt() == null
                || providerUserId == null
                || providerUserId.isBlank()
                || providerUserId.length() > 255
                || email == null
                || email.isBlank()
                || email.length() > 255
                || !Boolean.TRUE.equals(emailVerified)) {
            throw invalidToken();
        }

        String nonce = jwt.getClaimAsString("nonce");

        googleNonceService.validateAndConsume(
                nonce,
                browserToken
        );

        return new GoogleUserInfo(
                providerUserId,
                email,
                name
        );
    }

    private ApiException invalidToken() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_GOOGLE_TOKEN",
                "유효하지 않은 Google 인증 정보입니다."
        );
    }

    private ApiException googleConnectionError() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "GOOGLE_CONNECTION_ERROR",
                "Google 인증 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."
        );
    }
}