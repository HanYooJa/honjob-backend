package com.honjob.controller;

import com.honjob.dto.CertificateCreateResponse;
import com.honjob.dto.CertificateRequest;
import com.honjob.dto.CertificateResponse;
import com.honjob.response.ApiResponse;
import com.honjob.service.CertificateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.util.List;

@RestController
public class CertificateController {

    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @PostMapping("/certificates")
    public ApiResponse<CertificateCreateResponse> addCertificate(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CertificateRequest request) {

        CertificateCreateResponse response =
                certificateService.addCertificate(userId, request);

        return new ApiResponse<>(
                true,
                "자격증이 등록되었습니다.",
                response
        );
    }

    @GetMapping("/certificates")
    public ApiResponse<List<CertificateResponse>> getCertificates(
            @AuthenticationPrincipal Long userId) {

        List<CertificateResponse> response =
                certificateService.getCertificates(userId);

        return new ApiResponse<>(
                true,
                "자격증 목록 조회에 성공했습니다.",
                response
        );
    }

    @PutMapping("/certificates/{certificateId}")
    public ApiResponse<Void> updateCertificate(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long certificateId,
            @Valid @RequestBody CertificateRequest request) {

        certificateService.updateCertificate(
                userId,
                certificateId,
                request
        );

        return new ApiResponse<>(
                true,
                "자격증 정보가 수정되었습니다.",
                null
        );
    }

    @DeleteMapping("/certificates/{certificateId}")
    public ApiResponse<Void> deleteCertificate(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long certificateId) {

        certificateService.deleteCertificate(
                userId,
                certificateId
        );

        return new ApiResponse<>(
                true,
                "자격증이 삭제되었습니다.",
                null
        );
    }
}