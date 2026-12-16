package com.honjob.controller;

import com.honjob.dto.SignUpRequest;
import com.honjob.dto.SignUpResponse;
import com.honjob.service.UserService;
import com.honjob.response.ApiResponse;
import com.honjob.dto.UserInfoResponse;
import com.honjob.dto.UserUpdateRequest;
import com.honjob.dto.UserUpdateResponse;
import com.honjob.dto.UserDeleteResponse;
import com.honjob.dto.EmailCheckRequest;
import com.honjob.dto.EmailCheckResponse;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.validation.Valid;

@RestController
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/users/check-email")
    public ApiResponse<EmailCheckResponse> checkEmail(
            @Valid @RequestBody EmailCheckRequest request) {

        EmailCheckResponse result = userService.checkEmail(request.getEmail());

        return new ApiResponse<>(
                true,
                result.isAvailable()
                        ? "사용 가능한 이메일입니다."
                        : "이미 사용 중인 이메일입니다.",
                result
        );
    }

    @PostMapping("/users")
    public ApiResponse<SignUpResponse> signUp(
            @Valid @RequestBody SignUpRequest request) {

        SignUpResponse user = userService.signUp(request);

        return new ApiResponse<>(
                true,
                "회원가입이 완료되었습니다.",
                user
        );
    }

    @GetMapping("/users/me")
    public ApiResponse<UserInfoResponse> getMyInfo(
            Authentication authentication) {

        Long userId = (Long) authentication.getPrincipal();

        UserInfoResponse user = userService.getMyInfo(userId);

        return new ApiResponse<>(
                true,
                "회원 정보 조회에 성공했습니다.",
                user
        );
    }

    @PatchMapping("/users/me")
    public ApiResponse<UserUpdateResponse> updateMyInfo(
            Authentication authentication,
            @Valid @RequestBody UserUpdateRequest request) {

        Long userId = (Long) authentication.getPrincipal();

        UserUpdateResponse user = userService.updateMyInfo(userId, request);

        return new ApiResponse<>(
                true,
                "회원 정보가 수정되었습니다.",
                user
        );
    }

    @DeleteMapping("/users/me")
    public ApiResponse<UserDeleteResponse> deleteMyAccount(
            Authentication authentication) {

        Long userId = (Long) authentication.getPrincipal();

        UserDeleteResponse result = userService.deleteMyAccount(userId);

        return new ApiResponse<>(
                true,
                "회원 탈퇴가 완료되었습니다.",
                result
        );
    }
}
