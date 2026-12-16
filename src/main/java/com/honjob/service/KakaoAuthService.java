package com.honjob.service;

import com.honjob.dto.KakaoLoginRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.Map;

@Service
public class KakaoAuthService {

    private static final String TOKEN_URL =
            "https://kauth.kakao.com/oauth/token";

    private static final String USER_INFO_URL =
            "https://kapi.kakao.com/v2/user/me";

    private final KakaoStateService kakaoStateService;
    private final RestClient restClient;

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;

    @Autowired
    public KakaoAuthService(
            KakaoStateService kakaoStateService,
            @Value("${kakao.client-id}") String clientId,
            @Value("${kakao.client-secret}") String clientSecret,
            @Value("${kakao.redirect-uri}") String redirectUri
    ) {
        this(
                kakaoStateService,
                clientId,
                clientSecret,
                redirectUri,
                createRestClient()
        );
    }

    public KakaoAuthService(
            KakaoStateService kakaoStateService,
            String clientId,
            String clientSecret,
            String redirectUri,
            RestClient restClient
    ) {
        this.kakaoStateService = kakaoStateService;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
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

    public SocialUserInfo authenticate(KakaoLoginRequest request) {

        kakaoStateService.validateAndConsume(
                request.state(),
                request.browserToken()
        );

        String accessToken = requestAccessToken(request.code());

        return requestUserInfo(accessToken);
    }

    private String requestAccessToken(String code) {

        MultiValueMap<String, String> form =
                new LinkedMultiValueMap<>();

        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("redirect_uri", redirectUri);
        form.add("code", code);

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
                    "KAKAO_TOKEN_REQUEST_FAILED",
                    "카카오 인증에 실패했습니다. 다시 시도해주세요."
            );
        }

        if (response == null
                || !(response.get("access_token") instanceof String accessToken)
                || accessToken.isBlank()) {

            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_KAKAO_TOKEN",
                    "유효하지 않은 카카오 인증 정보입니다."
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
                    "KAKAO_USER_INFO_REQUEST_FAILED",
                    "카카오 사용자 정보를 조회하지 못했습니다."
            );
        }

        if (response == null
                || !(response.get("id") instanceof Number userId)
                || userId.longValue() <= 0
                || !(response.get("kakao_account") instanceof Map<?, ?> account)) {

            throw invalidUserInfo();
        }

        if (!(account.get("email") instanceof String email)
                || email.isBlank()
                || email.length() > 255
                || !Boolean.TRUE.equals(account.get("is_email_valid"))
                || !Boolean.TRUE.equals(account.get("is_email_verified"))) {

            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_KAKAO_EMAIL",
                    "유효하고 인증된 카카오 이메일이 필요합니다."
            );
        }

        String name = "";

        if (account.get("profile") instanceof Map<?, ?> profile
                && profile.get("nickname") instanceof String nickname) {

            name = nickname;
        }

        return new SocialUserInfo(
                "KAKAO",
                userId.toString(),
                email,
                name
        );
    }

    private ApiException invalidUserInfo() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_KAKAO_USER_INFO",
                "유효하지 않은 카카오 사용자 정보입니다."
        );
    }
}