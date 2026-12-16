package com.honjob.controller;

import com.honjob.service.LoginService;
import com.honjob.dto.LoginRequest;
import com.honjob.dto.LoginResponse;
import com.honjob.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
public class LoginController {

    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse user = loginService.login(request);

        return new ApiResponse<>(
                true,
                "로그인에 성공했습니다.",
                user
        );
    }
}
