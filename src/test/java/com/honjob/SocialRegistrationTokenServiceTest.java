package com.honjob;

import com.honjob.dto.SocialUserInfo;
import com.honjob.dto.LoginResponse;
import com.honjob.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.honjob.service.SocialRegistrationTokenService;

import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SocialRegistrationTokenServiceTest {

    private SocialRegistrationTokenService tokenService;
    private SocialUserInfo socialUserInfo;
    private LoginResponse loginResponse;

    private static final String BROWSER_TOKEN = "test-browser-token";

    @BeforeEach
    void setUp() {
        tokenService = new SocialRegistrationTokenService();

        socialUserInfo = new SocialUserInfo(
                "GOOGLE",
                "test-google-user-id",
                "google-test@example.com",
                "테스트 사용자"
        );

        loginResponse = mock(LoginResponse.class);
    }

    @Test
    @DisplayName("정상적인 회원가입 인증 토큰은 사용할 수 있다")
    void validTokenSucceeds() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        LoginResponse response = tokenService.completeRegistration(
                token,
                BROWSER_TOKEN,
                userInfo -> {
                    assertEquals(socialUserInfo, userInfo);
                    return loginResponse;
                }
        );

        assertSame(loginResponse, response);
    }

    @Test
    @DisplayName("회원가입에 성공한 토큰은 재사용할 수 없다")
    void consumedTokenCannotBeReused() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        tokenService.completeRegistration(
                token,
                BROWSER_TOKEN,
                userInfo -> loginResponse
        );

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        BROWSER_TOKEN,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("존재하지 않는 토큰은 사용할 수 없다")
    void unknownTokenFails() {
        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        "unknown-token",
                        BROWSER_TOKEN,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("browserToken이 일치하지 않으면 회원가입에 실패한다")
    void mismatchedBrowserTokenFails() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        "invalid-browser-token",
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("회원가입 인증 토큰이 누락되면 실패한다")
    void missingTokenFails() {
        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        null,
                        BROWSER_TOKEN,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("browserToken이 누락되면 실패한다")
    void missingBrowserTokenFails() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        null,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("유효기간이 만료된 토큰은 사용할 수 없다")
    @SuppressWarnings("unchecked")
    void expiredTokenFails() throws Exception {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        Map<String, Object> registrations =
                (Map<String, Object>) ReflectionTestUtils.getField(
                        tokenService,
                        "registrations"
                );

        assertNotNull(registrations);

        Object registrationInfo = registrations.get(token);

        assertNotNull(registrationInfo);

        Constructor<?> constructor =
                registrationInfo.getClass().getDeclaredConstructor(
                        SocialUserInfo.class,
                        String.class,
                        Instant.class
                );

        constructor.setAccessible(true);

        Object expiredRegistrationInfo = constructor.newInstance(
                socialUserInfo,
                BROWSER_TOKEN,
                Instant.now().minusSeconds(1)
        );

        registrations.put(token, expiredRegistrationInfo);

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        BROWSER_TOKEN,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );

        assertFalse(registrations.containsKey(token));
    }

    @Test
    @DisplayName("잘못된 browserToken 입력 후 정상적으로 재시도할 수 있다")
    void validRetryAfterBrowserTokenMismatch() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        "invalid-browser-token",
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );

        LoginResponse response = tokenService.completeRegistration(
                token,
                BROWSER_TOKEN,
                userInfo -> loginResponse
        );

        assertSame(loginResponse, response);
    }

    @Test
    @DisplayName("회원가입 실패 시 토큰을 유지하여 재시도할 수 있다")
    void registrationFailureAllowsRetry() {
        String token = tokenService.createToken(
                socialUserInfo,
                BROWSER_TOKEN
        );

        Function<SocialUserInfo, LoginResponse> failingAction =
                userInfo -> {
                    throw new ApiException(
                            org.springframework.http.HttpStatus.CONFLICT,
                            "DUPLICATE_USERNAME",
                            "이미 사용 중인 이름입니다."
                    );
                };

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        BROWSER_TOKEN,
                        failingAction
                )
        );

        LoginResponse response = tokenService.completeRegistration(
                token,
                BROWSER_TOKEN,
                userInfo -> loginResponse
        );

        assertSame(loginResponse, response);

        assertThrows(ApiException.class, () ->
                tokenService.completeRegistration(
                        token,
                        BROWSER_TOKEN,
                        userInfo -> fail("회원가입 로직이 실행되면 안 됩니다.")
                )
        );
    }

    @Test
    @DisplayName("browserToken이 없으면 회원가입 인증 토큰을 발급하지 않는다")
    void cannotCreateTokenWithoutBrowserToken() {
        assertThrows(ApiException.class, () ->
                tokenService.createToken(socialUserInfo, null)
        );

        assertThrows(ApiException.class, () ->
                tokenService.createToken(socialUserInfo, "")
        );

        assertThrows(ApiException.class, () ->
                tokenService.createToken(socialUserInfo, " ")
        );
    }
}