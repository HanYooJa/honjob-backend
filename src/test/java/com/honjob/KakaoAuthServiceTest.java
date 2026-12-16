package com.honjob;

import com.honjob.dto.KakaoLoginRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;
import com.honjob.service.KakaoAuthService;
import com.honjob.service.KakaoStateService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class KakaoAuthServiceTest {

    private static final String TOKEN_URL =
            "https://kauth.kakao.com/oauth/token";

    private static final String USER_INFO_URL =
            "https://kapi.kakao.com/v2/user/me";

    private KakaoStateService kakaoStateService;
    private KakaoAuthService kakaoAuthService;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        kakaoStateService = new KakaoStateService();

        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        kakaoAuthService = new KakaoAuthService(
                kakaoStateService,
                "test-client-id",
                "test-client-secret",
                "http://localhost:5173/auth/kakao/callback",
                builder.build()
        );
    }

    @Test
    void authenticate_success() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "email": "kakao@example.com",
                        "is_email_valid": true,
                        "is_email_verified": true,
                        "profile": {
                            "nickname": "카카오테스트"
                        }
                    }
                }
                """);

        SocialUserInfo userInfo =
                kakaoAuthService.authenticate(createRequest());

        assertEquals("KAKAO", userInfo.provider());
        assertEquals("123456789", userInfo.providerUserId());
        assertEquals("kakao@example.com", userInfo.email());
        assertEquals("카카오테스트", userInfo.name());

        mockServer.verify();
    }

    @Test
    void authenticate_invalidState() {
        KakaoLoginRequest request = new KakaoLoginRequest(
                "test-code",
                "invalid-state",
                "invalid-browser-token"
        );

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_STATE"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_tokenRequestFailed() {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertAuthError(
                createRequest(),
                HttpStatus.BAD_GATEWAY,
                "KAKAO_TOKEN_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingAccessToken() {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{}",
                        MediaType.APPLICATION_JSON
                ));

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_TOKEN"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_blankAccessToken() {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        """
                                {"access_token": " "}
                                """,
                        MediaType.APPLICATION_JSON
                ));

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_TOKEN"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_userInfoRequestFailed() {
        mockTokenSuccess();

        mockServer.expect(requestTo(USER_INFO_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer test-access-token"
                ))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertAuthError(
                createRequest(),
                HttpStatus.BAD_GATEWAY,
                "KAKAO_USER_INFO_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_invalidUserInfo() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 0,
                    "kakao_account": {}
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingEmail() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "is_email_valid": true,
                        "is_email_verified": true
                    }
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_invalidEmail() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "email": "kakao@example.com",
                        "is_email_valid": false,
                        "is_email_verified": true
                    }
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_unverifiedEmail() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "email": "kakao@example.com",
                        "is_email_valid": true,
                        "is_email_verified": false
                    }
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingNickname() {
        mockTokenSuccess();

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "email": "kakao@example.com",
                        "is_email_valid": true,
                        "is_email_verified": true
                    }
                }
                """);

        SocialUserInfo userInfo =
                kakaoAuthService.authenticate(createRequest());

        assertEquals("KAKAO", userInfo.provider());
        assertEquals("123456789", userInfo.providerUserId());
        assertEquals("kakao@example.com", userInfo.email());
        assertEquals("", userInfo.name());

        mockServer.verify();
    }

    @Test
    void authenticate_tooLongEmail() {
        mockTokenSuccess();

        String email = "a".repeat(256) + "@example.com";

        mockUserInfo("""
                {
                    "id": 123456789,
                    "kakao_account": {
                        "email": "%s",
                        "is_email_valid": true,
                        "is_email_verified": true
                    }
                }
                """.formatted(email));

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_tokenServerError() {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                );

        assertAuthError(
                createRequest(),
                HttpStatus.BAD_GATEWAY,
                "KAKAO_TOKEN_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    private KakaoLoginRequest createRequest() {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        return new KakaoLoginRequest(
                "test-code",
                response.state(),
                response.browserToken()
        );
    }

    private void mockTokenSuccess() {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_FORM_URLENCODED
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "grant_type=authorization_code"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "client_id=test-client-id"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "client_secret=test-client-secret"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "redirect_uri=http%3A%2F%2Flocalhost%3A5173%2Fauth%2Fkakao%2Fcallback"
                        )
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString(
                                "code=test-code"
                        )
                ))
                .andRespond(withSuccess(
                        """
                                {"access_token": "test-access-token"}
                                """,
                        MediaType.APPLICATION_JSON
                ));
    }

    private void mockUserInfo(String json) {
        mockServer.expect(requestTo(USER_INFO_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer test-access-token"
                ))
                .andRespond(withSuccess(
                        json,
                        MediaType.APPLICATION_JSON
                ));
    }

    private void assertAuthError(
            KakaoLoginRequest request,
            HttpStatus expectedStatus,
            String expectedErrorCode
    ) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> kakaoAuthService.authenticate(request)
        );

        assertEquals(expectedStatus, exception.getStatus());
        assertEquals(expectedErrorCode, exception.getErrorCode());
    }
}