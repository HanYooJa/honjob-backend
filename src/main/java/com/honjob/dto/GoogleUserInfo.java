package com.honjob.dto;

public record GoogleUserInfo(
        String providerUserId,
        String email,
        String name
) {
}