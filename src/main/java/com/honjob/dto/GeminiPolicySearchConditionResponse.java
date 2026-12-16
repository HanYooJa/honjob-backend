package com.honjob.dto;

public record GeminiPolicySearchConditionResponse(
        String keyword,
        String region,
        Integer age,
        String applicationType
) {
}
