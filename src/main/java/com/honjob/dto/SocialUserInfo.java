package com.honjob.dto;

public record SocialUserInfo(
        String provider,
        String providerUserId,
        String email,
        String name
) {
}
