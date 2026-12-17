package com.honjob.controller;

import com.honjob.dto.RecommendationResponse;
import com.honjob.response.ApiResponse;
import com.honjob.service.RecommendationService;
import com.honjob.dto.RecommendationCandidatesResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<RecommendationResponse>> getRecommendations(
            @AuthenticationPrincipal Long userId
    ) {
        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "맞춤 채용공고 추천에 성공했습니다.", response)
        );
    }

    @GetMapping("/commute-candidates")
    public ResponseEntity<ApiResponse<RecommendationCandidatesResponse>>
    getRecommendationCandidates(
            @AuthenticationPrincipal Long userId
    ) {
        RecommendationCandidatesResponse response =
                recommendationService.getRecommendationCandidates(userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "맞춤 추천 후보 조회에 성공했습니다.",
                        response
                )
        );
    }
}
