package com.honjob.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class SignUpRequest {
    @NotBlank
    @Email
    private String email;

    @NotBlank(message = "비밀번호를 입력해주세요.")
    @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
    @Pattern(
            regexp = "^(?=.*[a-zA-Z])(?=.*[0-9])(?=.*[\\p{P}\\p{S}])[^\\s\\p{Z}]+$",
            message = "비밀번호는 영문, 숫자, 특수문자를 포함해야 하며 공백은 사용할 수 없습니다."
    )
    private String password;

    @NotBlank
    private String username;

    private String phoneNumber;
    private String location;
    private String desiredJob;
    private Integer maxCommuteTime;
    private Boolean termsAgreed;
    private Boolean privacyAgreed;
    private boolean marketingAgreed;
}
