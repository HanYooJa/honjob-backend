package com.honjob.controller;

import com.honjob.dto.ResumeRequest;
import com.honjob.dto.ResumeResponse;
import com.honjob.response.ApiResponse;
import com.honjob.service.ResumeService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @GetMapping("/resumes/me")
    public ApiResponse<ResumeResponse> getResume(
            @AuthenticationPrincipal Long userId) {

        ResumeResponse resume = resumeService.getResume(userId);

        return new ApiResponse<>(
                true,
                "이력서 조회에 성공했습니다.",
                resume
        );
    }

    @PostMapping("/resumes/me")
    public ApiResponse<ResumeResponse> createResume(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ResumeRequest request) {

        ResumeResponse resume = resumeService.createResume(userId, request);

        return new ApiResponse<>(
                true,
                "이력서가 등록되었습니다.",
                resume
        );
    }

    @PutMapping("/resumes/me")
    public ApiResponse<ResumeResponse> updateResume(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ResumeRequest request) {

        ResumeResponse resume = resumeService.updateResume(userId, request);

        return new ApiResponse<>(
                true,
                "이력서가 수정되었습니다.",
                resume
        );
    }

    @DeleteMapping("/resumes/me")
    public ApiResponse<Void> deleteResume(
            @AuthenticationPrincipal Long userId) {

        resumeService.deleteResume(userId);

        return new ApiResponse<>(
                true,
                "이력서가 삭제되었습니다.",
                null
        );
    }
}