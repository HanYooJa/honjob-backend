package com.honjob.controller;

import com.honjob.dto.NaverLoginRequest;
import com.honjob.dto.LoginResponse;
import com.honjob.dto.SocialLoginResponse;
import com.honjob.dto.SocialRegistrationRequest;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;
import com.honjob.service.NaverAuthService;
import com.honjob.service.NaverStateService;
import com.honjob.service.SocialAuthService;
import com.honjob.service.SocialRegistrationTokenService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/naver")
public class NaverAuthController {

    private final NaverStateService naverStateService;
    private final NaverAuthService naverAuthService;
    private final SocialAuthService socialAuthService;
    private final SocialRegistrationTokenService
            socialRegistrationTokenService;

    public NaverAuthController(
            NaverStateService naverStateService,
            NaverAuthService naverAuthService,
            SocialAuthService socialAuthService,
            SocialRegistrationTokenService socialRegistrationTokenService
    ) {
        this.naverStateService = naverStateService;
        this.naverAuthService = naverAuthService;
        this.socialAuthService = socialAuthService;
        this.socialRegistrationTokenService =
                socialRegistrationTokenService;
    }

    @PostMapping("/state")
    public NaverStateService.StateResponse createState() {
        return naverStateService.createState();
    }

    @PostMapping
    public SocialLoginResponse loginWithNaver(
            @Valid @RequestBody NaverLoginRequest request
    ) {
        SocialUserInfo socialUserInfo =
                naverAuthService.authenticate(request);

        return socialAuthService.loginWithSocial(
                socialUserInfo,
                request.browserToken()
        );
    }

    @PostMapping("/signup")
    public LoginResponse signUpWithNaver(
            @Valid @RequestBody SocialRegistrationRequest request
    ) {
        return socialRegistrationTokenService.completeRegistration(
                request.registrationToken(),
                request.browserToken(),
                socialUserInfo -> {
                    if (!"NAVER".equals(socialUserInfo.provider())) {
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