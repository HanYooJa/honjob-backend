package com.honjob.controller;

import com.honjob.dto.PasswordForgotRequest;
import com.honjob.dto.PasswordResetVerifyRequest;
import com.honjob.dto.PasswordResetRequest;
import com.honjob.response.ApiResponse;
import com.honjob.service.PasswordResetService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(
            PasswordResetService passwordResetService
    ) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/users/password/forgot")
    public ApiResponse<Void> forgotPassword(
            @Valid @RequestBody PasswordForgotRequest request
    ) {
        passwordResetService.forgotPassword(request.getEmail());

        return new ApiResponse<>(
                true,
                "가입된 이메일이라면 비밀번호 재설정 링크가 발송됩니다.",
                null
        );
    }

    @PostMapping("/users/password/verify")
    public ApiResponse<Void> verifyToken(
            @Valid @RequestBody PasswordResetVerifyRequest request
    ) {
        passwordResetService.verifyToken(request.getToken());

        return new ApiResponse<>(
                true,
                "유효한 인증 링크입니다.",
                null
        );
    }

    @PostMapping("/users/password/reset")
    public ApiResponse<Void> resetPassword(
            @Valid @RequestBody PasswordResetRequest request
    ) {
        passwordResetService.resetPassword(
                request.getToken(),
                request.getNewPassword()
        );

        return new ApiResponse<>(
                true,
                "비밀번호가 변경되었습니다.",
                null
        );
    }
}