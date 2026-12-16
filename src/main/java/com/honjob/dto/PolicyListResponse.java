package com.honjob.dto;

import java.time.LocalDate;

public record PolicyListResponse(
        Long policyId,
        String policyName,
        String description,
        String region,
        Integer minAge,
        Integer maxAge,
        String applicationType,
        LocalDate applicationStart,
        LocalDate applicationEnd
) {
}
