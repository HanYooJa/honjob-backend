package com.honjob.service;

import com.honjob.dto.SocialUserInfo;
import com.honjob.dto.LoginResponse;
import com.honjob.dto.SocialLoginResponse;
import com.honjob.entity.SocialAccount;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.jwt.JwtTokenProvider;
import com.honjob.repository.SocialAccountRepository;
import com.honjob.repository.UserRepository;
import com.honjob.dto.SocialSignUpRequest;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.time.LocalDateTime;

@Service
public class SocialAuthService {

    private final SocialAccountRepository socialAccountRepository;
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final SocialRegistrationTokenService
            socialRegistrationTokenService;

    public SocialAuthService(
            SocialAccountRepository socialAccountRepository,
            UserRepository userRepository,
            JwtTokenProvider jwtTokenProvider,
            SocialRegistrationTokenService socialRegistrationTokenService
    ) {
        this.socialAccountRepository = socialAccountRepository;
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.socialRegistrationTokenService =
                socialRegistrationTokenService;
    }

    @Transactional(readOnly = true)
    public SocialLoginResponse loginWithSocial(
            SocialUserInfo socialUserInfo,
            String browserToken
    ) {
        Optional<SocialAccount> optionalSocialAccount =
                socialAccountRepository.findByProviderAndProviderUserId(
                        socialUserInfo.provider(),
                        socialUserInfo.providerUserId()
                );

        if (optionalSocialAccount.isPresent()) {
            User user = optionalSocialAccount.get().getUser();

            return new SocialLoginResponse(
                    false,
                    createLoginResponse(user),
                    null,
                    null,
                    null
            );
        }

        if (userRepository.existsByEmail(socialUserInfo.email())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SOCIAL_EMAIL_ALREADY_EXISTS",
                    "이미 가입된 이메일입니다. 기존 로그인 방식을 이용해주세요."
            );
        }

        String registrationToken =
                socialRegistrationTokenService.createToken(
                        socialUserInfo,
                        browserToken
                );

        return new SocialLoginResponse(
                true,
                null,
                registrationToken,
                socialUserInfo.email(),
                socialUserInfo.name()
        );
    }

    @Transactional
    public LoginResponse signUpWithSocial(
            SocialUserInfo socialUserInfo,
            SocialSignUpRequest request
    ) {
        if (!request.termsAgreed()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "TERMS_AGREEMENT_REQUIRED",
                    "이용약관에 동의해주세요."
            );
        }

        if (!request.privacyAgreed()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "PRIVACY_AGREEMENT_REQUIRED",
                    "개인정보 수집 및 이용에 동의해주세요."
            );
        }

        if (socialAccountRepository
                .findByProviderAndProviderUserId(
                        socialUserInfo.provider(),
                        socialUserInfo.providerUserId()
                ).isPresent()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SOCIAL_ACCOUNT_ALREADY_EXISTS",
                    "이미 가입된 소셜 계정입니다."
            );
        }

        if (userRepository.existsByEmail(socialUserInfo.email())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "SOCIAL_EMAIL_ALREADY_EXISTS",
                    "이미 가입된 이메일입니다. 기존 로그인 방식을 이용해주세요."
            );
        }

        String username = request.username().trim();

        if (userRepository.existsByUsername(username)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "USERNAME_ALREADY_EXISTS",
                    "이미 사용 중인 이름입니다."
            );
        }

        User user = new User();
        user.setEmail(socialUserInfo.email());
        user.setUsername(username);
        user.setPassword(null);
        user.setTermsAgreed(true);
        user.setPrivacyAgreed(true);
        user.setMarketingAgreed(request.marketingAgreed());
        user.setAgreedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        SocialAccount socialAccount = new SocialAccount();
        socialAccount.setUser(savedUser);
        socialAccount.setProvider(socialUserInfo.provider());
        socialAccount.setProviderUserId(
                socialUserInfo.providerUserId()
        );

        socialAccountRepository.save(socialAccount);

        return createLoginResponse(savedUser);
    }

    private LoginResponse createLoginResponse(User user) {
        String accessToken =
                jwtTokenProvider.createAccessToken(user.getUserId());

        return new LoginResponse(
                accessToken,
                user.getUserId(),
                user.getEmail(),
                user.getUsername()
        );
    }
}