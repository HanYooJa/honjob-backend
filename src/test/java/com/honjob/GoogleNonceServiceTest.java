package com.honjob.service;

import com.honjob.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GoogleNonceServiceTest {

    private GoogleNonceService googleNonceService;

    @BeforeEach
    void setUp() {
        googleNonceService = new GoogleNonceService();
    }

    @Test
    @DisplayName("정상적인 nonce와 browserToken은 인증에 성공한다")
    void validNonceSucceeds() {
        var response = googleNonceService.createNonce();

        assertDoesNotThrow(() ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        response.browserToken()
                )
        );
    }

    @Test
    @DisplayName("이미 사용한 nonce는 재사용할 수 없다")
    void consumedNonceCannotBeReused() {
        var response = googleNonceService.createNonce();

        googleNonceService.validateAndConsume(
                response.nonce(),
                response.browserToken()
        );

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        response.browserToken()
                )
        );
    }

    @Test
    @DisplayName("존재하지 않는 nonce는 인증에 실패한다")
    void unknownNonceFails() {
        var response = googleNonceService.createNonce();

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        "unknown-nonce",
                        response.browserToken()
                )
        );
    }

    @Test
    @DisplayName("browserToken이 일치하지 않으면 인증에 실패한다")
    void mismatchedBrowserTokenFails() {
        var response = googleNonceService.createNonce();

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        "invalid-browser-token"
                )
        );
    }

    @Test
    @DisplayName("nonce가 누락되면 인증에 실패한다")
    void missingNonceFails() {
        var response = googleNonceService.createNonce();

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        null,
                        response.browserToken()
                )
        );
    }

    @Test
    @DisplayName("browserToken이 누락되면 인증에 실패한다")
    void missingBrowserTokenFails() {
        var response = googleNonceService.createNonce();

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        null
                )
        );
    }

    @Test
    @DisplayName("유효기간이 만료된 nonce는 인증에 실패한다")
    @SuppressWarnings("unchecked")
    void expiredNonceFails() throws Exception {
        var response = googleNonceService.createNonce();

        Map<String, Object> nonces =
                (Map<String, Object>) ReflectionTestUtils.getField(
                        googleNonceService,
                        "nonces"
                );

        assertNotNull(nonces);

        Object nonceInfo = nonces.get(response.nonce());

        assertNotNull(nonceInfo);

        Constructor<?> constructor =
                nonceInfo.getClass().getDeclaredConstructor(
                        String.class,
                        Instant.class
                );

        constructor.setAccessible(true);

        Object expiredNonceInfo = constructor.newInstance(
                response.browserToken(),
                Instant.now().minusSeconds(1)
        );

        nonces.put(response.nonce(), expiredNonceInfo);

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        response.browserToken()
                )
        );

        assertFalse(nonces.containsKey(response.nonce()));
    }

    @Test
    @DisplayName("잘못된 browserToken 입력 후 정상 인증을 재시도할 수 있다")
    void validRetryAfterBrowserTokenMismatch() {
        var response = googleNonceService.createNonce();

        assertThrows(ApiException.class, () ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        "invalid-browser-token"
                )
        );

        assertDoesNotThrow(() ->
                googleNonceService.validateAndConsume(
                        response.nonce(),
                        response.browserToken()
                )
        );
    }
}