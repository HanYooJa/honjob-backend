package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;

public record KakaoLoginRequest(
        @NotBlank(message = "카카오 인가 코드는 필수입니다.")
        String code,

        @NotBlank(message = "카카오 인증 상태값은 필수입니다.")
        String state,

        @NotBlank(message = "브라우저 인증 토큰은 필수입니다.")
        String browserToken
) {
}