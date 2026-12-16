package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SocialSignUpRequest(

        @NotBlank
        @Size(max = 50)
        String username,

        boolean termsAgreed,

        boolean privacyAgreed,

        boolean marketingAgreed
) {
}