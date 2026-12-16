package com.honjob.service;

import com.honjob.repository.UserRepository;
import com.honjob.dto.LoginRequest;
import com.honjob.dto.LoginResponse;
import com.honjob.entity.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import com.honjob.exception.ApiException;
import com.honjob.jwt.JwtTokenProvider;

@Service
public class LoginService {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public LoginService(UserRepository userRepository,
                        BCryptPasswordEncoder passwordEncoder,
                        JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "LOGIN_FAILED",
                        "이메일 또는 비밀번호가 올바르지 않습니다."
                ));

        if (user.getPassword() == null
                || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "LOGIN_FAILED",
                    "이메일 또는 비밀번호가 올바르지 않습니다."
            );
        }

        String accessToken = jwtTokenProvider.createAccessToken(user.getUserId());

        return new LoginResponse(
                accessToken,
                user.getUserId(),
                user.getEmail(),
                user.getUsername()
        );
    }
}
