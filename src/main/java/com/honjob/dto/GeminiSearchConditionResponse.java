package com.honjob.dto;

public record GeminiSearchConditionResponse(
        String keyword,
        String location,
        String jobCategory,
        String careerType,
        String employmentType,
        String certificate,
        Integer maxCommuteTime
) {
}
