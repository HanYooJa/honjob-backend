package com.honjob.dto;

import java.util.List;

public class RecommendationResponse {

    private List<RecommendationJobResponse> recommendations;

    public RecommendationResponse(
            List<RecommendationJobResponse> recommendations
    ) {
        this.recommendations = recommendations;
    }

    public List<RecommendationJobResponse> getRecommendations() {
        return recommendations;
    }
}
