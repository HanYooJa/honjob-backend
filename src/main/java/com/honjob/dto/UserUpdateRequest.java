package com.honjob.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserUpdateRequest {

    private String username;

    @Email
    private String email;

    @Pattern(
            regexp = "^(010[0-9]{8}|010-[0-9]{4}-[0-9]{4})$",
            message = "올바른 휴대전화 번호를 입력해 주세요."
    )
    private String phoneNumber;

    @Size(max = 100, message = "거주 지역은 100자 이하여야 합니다.")
    private String location;

    @Size(max = 255, message = "출발지는 255자 이하여야 합니다.")
    private String departureAddress;

    @Min(value = 0, message = "출퇴근 희망 시간은 0분 이상이어야 합니다.")
    @Max(value = 180, message = "출퇴근 희망 시간은 180분 이하여야 합니다.")
    private Integer maxCommuteTime;
}