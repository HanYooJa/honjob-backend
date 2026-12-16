package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PasswordResetVerifyRequest {

    @NotBlank(message = "인증 토큰을 입력해주세요.")
    @Size(max = 128)
    private String token;
}