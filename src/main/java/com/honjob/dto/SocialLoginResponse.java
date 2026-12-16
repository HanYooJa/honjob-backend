package com.honjob.dto;

public record SocialLoginResponse(
        boolean registrationRequired,
        LoginResponse login,
        String registrationToken,
        String email,
        String name
) {
}