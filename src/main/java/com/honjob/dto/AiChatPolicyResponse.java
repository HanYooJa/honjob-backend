package com.honjob.dto;

import java.time.LocalDate;

public record AiChatPolicyResponse(
        Long policyId,
        String policyName,
        String description,
        String eligibility,
        String supportDetails,
        LocalDate applicationStart,
        LocalDate applicationEnd,
        String applicationStatus,
        String applicationType,
        String applicationUrl,
        String sourceUrl,
        LocalDate lastVerifiedAt,
        String recommendationReason
) {
}
