package com.honjob;

import com.honjob.dto.NaverLoginRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;
import com.honjob.service.NaverAuthService;
import com.honjob.service.NaverStateService;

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
import static org.hamcrest.Matchers.containsString;

class NaverAuthServiceTest {

    private static final String TOKEN_URL =
            "https://nid.naver.com/oauth2.0/token";

    private static final String USER_INFO_URL =
            "https://openapi.naver.com/v1/nid/me";

    private NaverStateService naverStateService;
    private NaverAuthService naverAuthService;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        naverStateService = new NaverStateService();

        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        naverAuthService = new NaverAuthService(
                naverStateService,
                "test-client-id",
                "test-client-secret",
                builder.build()
        );
    }

    @Test
    void authenticate_success() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "message": "success",
                    "response": {
                        "id": "naver-test-user-id",
                        "email": "naver@example.com",
                        "nickname": "네이버테스트"
                    }
                }
                """);

        SocialUserInfo userInfo =
                naverAuthService.authenticate(request);

        assertEquals("NAVER", userInfo.provider());
        assertEquals("naver-test-user-id", userInfo.providerUserId());
        assertEquals("naver@example.com", userInfo.email());
        assertEquals("네이버테스트", userInfo.name());

        mockServer.verify();
    }

    @Test
    void authenticate_invalidState() {
        NaverLoginRequest request = new NaverLoginRequest(
                "test-code",
                "invalid-state",
                "invalid-browser-token"
        );

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_STATE"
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
                "NAVER_TOKEN_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingAccessToken() {
        mockTokenResponse("{}");

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_TOKEN"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_blankAccessToken() {
        mockTokenResponse("""
                {
                    "access_token": " "
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_TOKEN"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_tokenErrorResponse() {
        mockTokenResponse("""
                {
                    "error": "invalid_grant",
                    "error_description": "Invalid authorization code"
                }
                """);

        assertAuthError(
                createRequest(),
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_TOKEN"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_userInfoRequestFailed() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockServer.expect(requestTo(USER_INFO_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer test-access-token"
                ))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertAuthError(
                request,
                HttpStatus.BAD_GATEWAY,
                "NAVER_USER_INFO_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_invalidResultCode() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "99",
                    "message": "error",
                    "response": {
                        "id": "naver-test-user-id",
                        "email": "naver@example.com"
                    }
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingResponse() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "message": "success"
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingUserId() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "email": "naver@example.com"
                    }
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_blankUserId() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": " ",
                        "email": "naver@example.com"
                    }
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingEmail() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": "naver-test-user-id"
                    }
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_blankEmail() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": "naver-test-user-id",
                        "email": " "
                    }
                }
                """);

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_EMAIL"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_missingNickname() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": "naver-test-user-id",
                        "email": "naver@example.com"
                    }
                }
                """);

        SocialUserInfo userInfo =
                naverAuthService.authenticate(request);

        assertEquals("NAVER", userInfo.provider());
        assertEquals("naver-test-user-id", userInfo.providerUserId());
        assertEquals("naver@example.com", userInfo.email());
        assertEquals("", userInfo.name());

        mockServer.verify();
    }

    @Test
    void authenticate_tooLongUserId() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": "%s",
                        "email": "naver@example.com"
                    }
                }
                """.formatted("a".repeat(256)));

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO"
        );

        mockServer.verify();
    }

    @Test
    void authenticate_tooLongEmail() {
        NaverLoginRequest request = createRequest();

        mockTokenSuccess(request);

        String email = "a".repeat(256) + "@example.com";

        mockUserInfo("""
                {
                    "resultcode": "00",
                    "response": {
                        "id": "naver-test-user-id",
                        "email": "%s"
                    }
                }
                """.formatted(email));

        assertAuthError(
                request,
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_EMAIL"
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
                "NAVER_TOKEN_REQUEST_FAILED"
        );

        mockServer.verify();
    }

    private NaverLoginRequest createRequest() {
        NaverStateService.StateResponse response =
                naverStateService.createState();

        return new NaverLoginRequest(
                "test-code",
                response.state(),
                response.browserToken()
        );
    }

    private void mockTokenSuccess(NaverLoginRequest request) {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_FORM_URLENCODED
                ))
                .andExpect(content().string(
                        containsString("grant_type=authorization_code")
                ))
                .andExpect(content().string(
                        containsString("client_id=test-client-id")
                ))
                .andExpect(content().string(
                        containsString("client_secret=test-client-secret")
                ))
                .andExpect(content().string(
                        containsString("code=test-code")
                ))
                .andExpect(content().string(
                        containsString("state=" + request.state())
                ))
                .andRespond(withSuccess(
                        """
                                {"access_token": "test-access-token"}
                                """,
                        MediaType.APPLICATION_JSON
                ));
    }

    private void mockTokenResponse(String json) {
        mockServer.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        json,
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
            NaverLoginRequest request,
            HttpStatus expectedStatus,
            String expectedErrorCode
    ) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> naverAuthService.authenticate(request)
        );

        assertEquals(expectedStatus, exception.getStatus());
        assertEquals(expectedErrorCode, exception.getErrorCode());
    }
}