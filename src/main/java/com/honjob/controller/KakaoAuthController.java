package com.honjob.controller;

import com.honjob.dto.KakaoLoginRequest;
import com.honjob.dto.LoginResponse;
import com.honjob.dto.SocialLoginResponse;
import com.honjob.dto.SocialRegistrationRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;
import com.honjob.service.KakaoAuthService;
import com.honjob.service.KakaoStateService;
import com.honjob.service.SocialAuthService;
import com.honjob.service.SocialRegistrationTokenService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/kakao")
public class KakaoAuthController {

    private final KakaoStateService kakaoStateService;
    private final KakaoAuthService kakaoAuthService;
    private final SocialAuthService socialAuthService;
    private final SocialRegistrationTokenService
            socialRegistrationTokenService;

    public KakaoAuthController(
            KakaoStateService kakaoStateService,
            KakaoAuthService kakaoAuthService,
            SocialAuthService socialAuthService,
            SocialRegistrationTokenService socialRegistrationTokenService
    ) {
        this.kakaoStateService = kakaoStateService;
        this.kakaoAuthService = kakaoAuthService;
        this.socialAuthService = socialAuthService;
        this.socialRegistrationTokenService =
                socialRegistrationTokenService;
    }

    @PostMapping("/state")
    public KakaoStateService.StateResponse createState() {
        return kakaoStateService.createState();
    }

    @PostMapping
    public SocialLoginResponse loginWithKakao(
            @Valid @RequestBody KakaoLoginRequest request
    ) {
        SocialUserInfo socialUserInfo =
                kakaoAuthService.authenticate(request);

        return socialAuthService.loginWithSocial(
                socialUserInfo,
                request.browserToken()
        );
    }

    @PostMapping("/signup")
    public LoginResponse signUpWithKakao(
            @Valid @RequestBody SocialRegistrationRequest request
    ) {
        return socialRegistrationTokenService.completeRegistration(
                request.registrationToken(),
                request.browserToken(),
                socialUserInfo -> {
                    if (!"KAKAO".equals(socialUserInfo.provider())) {
                        throw new ApiException(
                                HttpStatus.UNAUTHORIZED,
                                "INVALID_SOCIAL_REGISTRATION_TOKEN",
                                "회원가입 인증 정보가 만료되었거나 유효하지 않습니다."
                        );
                    }

                    return socialAuthService.signUpWithSocial(
                            socialUserInfo,
                            request.signUpRequest()
                    );
                }
        );
    }
}