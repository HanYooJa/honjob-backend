package com.honjob.dto;

public record RecommendationCandidateResponse(
        RecommendationJobResponse job,
        Double latitude,
        Double longitude
) {
}