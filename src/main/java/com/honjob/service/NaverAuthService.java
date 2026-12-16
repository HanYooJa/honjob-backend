package com.honjob.service;

import com.honjob.dto.NaverLoginRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

@Service
public class NaverAuthService {

    private static final String TOKEN_URL =
            "https://nid.naver.com/oauth2.0/token";

    private static final String USER_INFO_URL =
            "https://openapi.naver.com/v1/nid/me";

    private final NaverStateService naverStateService;
    private final RestClient restClient;

    private final String clientId;
    private final String clientSecret;

    @Autowired
    public NaverAuthService(
            NaverStateService naverStateService,
            @Value("${naver.client-id}") String clientId,
            @Value("${naver.client-secret}") String clientSecret
    ) {
        this(
                naverStateService,
                clientId,
                clientSecret,
                createRestClient()
        );
    }

    public NaverAuthService(
            NaverStateService naverStateService,
            String clientId,
            String clientSecret,
            RestClient restClient
    ) {
        this.naverStateService = naverStateService;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.restClient = restClient;
    }

    private static RestClient createRestClient() {
        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public SocialUserInfo authenticate(NaverLoginRequest request) {

        naverStateService.validateAndConsume(
                request.state(),
                request.browserToken()
        );

        String accessToken = requestAccessToken(
                request.code(),
                request.state()
        );

        return requestUserInfo(accessToken);
    }

    private String requestAccessToken(
            String code,
            String state
    ) {
        MultiValueMap<String, String> form =
                new LinkedMultiValueMap<>();

        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("code", code);
        form.add("state", state);

        Map<?, ?> response;

        try {
            response = restClient.post()
                    .uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);

        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "NAVER_TOKEN_REQUEST_FAILED",
                    "네이버 인증에 실패했습니다. 다시 시도해주세요."
            );
        }

        if (response == null
                || response.containsKey("error")
                || !(response.get("access_token") instanceof String accessToken)
                || accessToken.isBlank()) {

            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_NAVER_TOKEN",
                    "유효하지 않은 네이버 인증 정보입니다."
            );
        }

        return accessToken;
    }

    private SocialUserInfo requestUserInfo(String accessToken) {

        Map<?, ?> response;

        try {
            response = restClient.get()
                    .uri(USER_INFO_URL)
                    .headers(headers ->
                            headers.setBearerAuth(accessToken)
                    )
                    .retrieve()
                    .body(Map.class);

        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "NAVER_USER_INFO_REQUEST_FAILED",
                    "네이버 사용자 정보를 조회하지 못했습니다."
            );
        }

        if (response == null
                || !"00".equals(response.get("resultcode"))
                || !(response.get("response") instanceof Map<?, ?> account)) {

            throw invalidUserInfo();
        }

        if (!(account.get("id") instanceof String userId)
                || userId.isBlank()
                || userId.length() > 255) {

            throw invalidUserInfo();
        }

        if (!(account.get("email") instanceof String email)
                || email.isBlank()
                || email.length() > 255) {

            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_NAVER_EMAIL",
                    "네이버 이메일 정보 제공에 동의해주세요."
            );
        }

        String name = "";

        if (account.get("nickname") instanceof String nickname) {
            name = nickname;
        }

        return new SocialUserInfo(
                "NAVER",
                userId,
                email,
                name
        );
    }

    private ApiException invalidUserInfo() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_NAVER_USER_INFO",
                "유효하지 않은 네이버 사용자 정보입니다."
        );
    }
}