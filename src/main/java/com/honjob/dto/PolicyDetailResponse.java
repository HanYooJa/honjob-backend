package com.honjob.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PolicyDetailResponse (
        Long policyId,
        String policyName,
        String description,
        String region,
        Integer minAge,
        Integer maxAge,
        String eligibility,
        String supportDetails,
        String applicationType,
        LocalDate applicationStart,
        LocalDate applicationEnd,
        String applicationUrl,
        String sourceUrl,
        LocalDateTime lastVerifiedAt
) {
}
