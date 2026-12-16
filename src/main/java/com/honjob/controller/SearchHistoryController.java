package com.honjob.controller;

import com.honjob.dto.SearchHistoryRequest;
import com.honjob.dto.SearchHistoryResponse;
import com.honjob.response.ApiResponse;
import com.honjob.service.SearchHistoryService;

import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;

import jakarta.validation.Valid;

@RestController
public class SearchHistoryController {

    private final SearchHistoryService searchHistoryService;

    public SearchHistoryController(SearchHistoryService searchHistoryService) {
        this.searchHistoryService = searchHistoryService;
    }

    @PostMapping("/search-history")
    public ApiResponse<SearchHistoryResponse> addSearchHistory(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SearchHistoryRequest request
    ) {
        SearchHistoryResponse response =
                searchHistoryService.addSearchHistory(userId, request);

        return new ApiResponse<>(
                true,
                "검색 기록이 저장되었습니다.",
                response
        );
    }

    @GetMapping("/search-history")
    public ApiResponse<List<SearchHistoryResponse>> getSearchHistories(
            @AuthenticationPrincipal Long userId
    ) {
        List<SearchHistoryResponse> response =
                searchHistoryService.getSearchHistories(userId);

        return new ApiResponse<>(
                true,
                "검색 기록 목록 조회에 성공했습니다.",
                response
        );
    }

    @DeleteMapping("/search-history/{searchHistoryId}")
    public ApiResponse<Void> deleteSearchHistory(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long searchHistoryId
    ) {
        searchHistoryService.deleteSearchHistory(userId, searchHistoryId);

        return new ApiResponse<>(
                true,
                "검색 기록이 삭제되었습니다.",
                null
        );
    }
}