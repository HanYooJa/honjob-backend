package com.honjob.dto;

import java.util.List;

public record GeminiRecommendationResponse(
        List<RecommendedJob> recommendations
) {
    public record RecommendedJob(
            Long jobId,
            String reason
    ) {
    }
}
