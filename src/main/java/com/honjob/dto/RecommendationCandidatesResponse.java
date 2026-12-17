package com.honjob.dto;

import java.util.List;

public record RecommendationCandidatesResponse(
        Integer maxCommuteTime,
        Double startLatitude,
        Double startLongitude,
        List<RecommendationCandidateResponse> candidates
) {
}