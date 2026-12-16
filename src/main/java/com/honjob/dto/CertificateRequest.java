package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
public class CertificateRequest {

    @NotBlank(message = "자격증 이름을 입력해주세요.")
    @Size(max = 100, message = "자격증 이름은 100자 이하여야 합니다.")
    private String name;

    @NotBlank(message = "발급기관을 입력해주세요.")
    @Size(max = 100, message = "발급기관은 100자 이하여야 합니다.")
    private String issuedBy;

    @NotNull(message = "취득일을 입력해주세요.")
    @PastOrPresent(message = "취득일은 오늘 이전 또는 오늘이어야 합니다.")
    private LocalDate issuedAt;

    private LocalDate expiresAt;

    @AssertTrue(message = "만료일은 취득일보다 이전일 수 없습니다.")
    public boolean isValidExpirationDate() {
        return issuedAt == null
                || expiresAt == null
                || !expiresAt.isBefore(issuedAt);
    }
}