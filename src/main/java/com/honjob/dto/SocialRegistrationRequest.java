package com.honjob.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SocialRegistrationRequest(

        @NotBlank
        @Size(max = 128)
        String registrationToken,

        @NotBlank
        @Size(max = 128)
        String browserToken,

        @NotNull
        @Valid
        SocialSignUpRequest signUpRequest
) {
}