package com.honjob.dto;

import java.util.List;

public record GeminiRecommendationRequest(
        String desiredJob,
        String location,
        Integer maxCommuteTime,
        List<String> certificates,
        String resumeCertificates,
        List<SearchCondition> recentSearches,
        List<FavoriteJob> favorites,
        List<CandidateJob> candidateJobs
) {
    public record SearchCondition(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate,
            Integer maxCommuteTime
    ) {
    }

    public record FavoriteJob(
            String title,
            String jobCategory
    ) {
    }

    public record CandidateJob(
            Long jobId,
            String title,
            String companyName,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String requiredSkills,
            Integer commuteTime
    ) {
    }
}
