package com.honjob.controller;

import com.honjob.dto.GoogleLoginRequest;
import com.honjob.dto.GoogleUserInfo;
import com.honjob.dto.LoginResponse;
import com.honjob.dto.SocialLoginResponse;
import com.honjob.dto.SocialRegistrationRequest;
import com.honjob.service.GoogleAuthService;
import com.honjob.service.GoogleNonceService;
import com.honjob.service.SocialAuthService;
import com.honjob.service.SocialRegistrationTokenService;
import com.honjob.dto.SocialUserInfo;
import com.honjob.exception.ApiException;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/auth/google")
public class SocialAuthController {

    private final GoogleNonceService googleNonceService;
    private final GoogleAuthService googleAuthService;
    private final SocialAuthService socialAuthService;
    private final SocialRegistrationTokenService
            socialRegistrationTokenService;

    public SocialAuthController(
            GoogleNonceService googleNonceService,
            GoogleAuthService googleAuthService,
            SocialAuthService socialAuthService,
            SocialRegistrationTokenService socialRegistrationTokenService
    ) {
        this.googleNonceService = googleNonceService;
        this.googleAuthService = googleAuthService;
        this.socialAuthService = socialAuthService;
        this.socialRegistrationTokenService =
                socialRegistrationTokenService;
    }

    @PostMapping("/nonce")
    public GoogleNonceService.NonceResponse createNonce() {
        return googleNonceService.createNonce();
    }

    @PostMapping
    public SocialLoginResponse loginWithGoogle(
            @Valid @RequestBody GoogleLoginRequest request
    ) {
        GoogleUserInfo googleUserInfo =
                googleAuthService.verifyIdToken(
                        request.idToken(),
                        request.browserToken()
                );

        SocialUserInfo socialUserInfo = new SocialUserInfo(
                "GOOGLE",
                googleUserInfo.providerUserId(),
                googleUserInfo.email(),
                googleUserInfo.name()
        );

        return socialAuthService.loginWithSocial(
                socialUserInfo,
                request.browserToken()
        );
    }

    @PostMapping("/signup")
    public LoginResponse signUpWithGoogle(
            @Valid @RequestBody SocialRegistrationRequest request
    ) {
        return socialRegistrationTokenService.completeRegistration(
                request.registrationToken(),
                request.browserToken(),
                socialUserInfo -> {
                    if (!"GOOGLE".equals(socialUserInfo.provider())) {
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