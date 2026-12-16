package com.honjob.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ResumeRequest {

    @NotBlank(message = "이력서 제목을 입력해 주세요.")
    @Size(max = 100, message = "이력서 제목은 100자 이내로 입력해 주세요.")
    private String title;

    @Size(max = 100, message = "희망 직무는 100자 이내로 입력해 주세요.")
    private String desiredJob;

    @Size(max = 255, message = "학력은 255자 이내로 입력해 주세요.")
    private String education;

    @Size(max = 255, message = "경력은 255자 이내로 입력해 주세요.")
    private String career;

    @Size(max = 2000, message = "보유 기술은 2000자 이내로 입력해 주세요.")
    private String skills;

    @Size(max = 2000, message = "보유 자격증은 2000자 이내로 입력해 주세요.")
    private String certificates;

    @Size(max = 5000, message = "자기소개는 5000자 이내로 입력해 주세요.")
    private String introduction;
}