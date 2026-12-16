package com.honjob.controller;

import com.honjob.service.FavoriteService;
import com.honjob.dto.FavoriteRequest;
import com.honjob.dto.FavoriteResponse;
import com.honjob.response.ApiResponse;
import com.honjob.dto.FavoriteListResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.util.List;

@RestController
public class FavoriteController {

    private final FavoriteService favoriteService;

    public FavoriteController(FavoriteService favoriteService) {
        this.favoriteService = favoriteService;
    }

    @PostMapping("/favorites")
    public ApiResponse<FavoriteResponse> addFavorite(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody FavoriteRequest request) {

        FavoriteResponse favorite = favoriteService.addFavorite(userId, request);

        return new ApiResponse<>(
                true,
                "즐겨찾기에 추가되었습니다.",
                favorite
        );
    }

    @GetMapping("/favorites")
    public ApiResponse<List<FavoriteListResponse>> getFavorites(
            @AuthenticationPrincipal Long userId) {

        List<FavoriteListResponse> favorites = favoriteService.getFavorites(userId);

        return new ApiResponse<>(
                true,
                "즐겨찾기 목록 조회에 성공했습니다.",
                favorites
        );
    }

    @DeleteMapping("/favorites/{jobId}")
    public ApiResponse<Void> deleteFavorite(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long jobId) {

        favoriteService.deleteFavorite(userId, jobId);

        return new ApiResponse<>(
                true,
                "즐겨찾기에서 삭제되었습니다.",
                null
        );
    }
}
