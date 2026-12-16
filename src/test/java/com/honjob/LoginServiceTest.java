package com.honjob;

import com.honjob.dto.LoginRequest;
import com.honjob.dto.LoginResponse;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.jwt.JwtTokenProvider;
import com.honjob.repository.UserRepository;
import com.honjob.service.LoginService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private LoginService loginService;

    private LoginRequest request;
    private User user;

    private static final Long USER_ID = 1L;
    private static final String EMAIL = "test@example.com";
    private static final String PASSWORD = "Test1234!";
    private static final String ENCODED_PASSWORD = "encoded-password";

    @BeforeEach
    void setUp() {
        request = new LoginRequest();
        request.setEmail(EMAIL);
        request.setPassword(PASSWORD);

        user = new User();
        user.setUserId(USER_ID);
        user.setEmail(EMAIL);
        user.setUsername("테스트 사용자");
        user.setPassword(ENCODED_PASSWORD);
    }

    @Test
    @DisplayName("일반 회원은 올바른 비밀번호로 로그인할 수 있다")
    void normalUserLoginSucceeds() {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .thenReturn(true);

        when(jwtTokenProvider.createAccessToken(USER_ID))
                .thenReturn("test-access-token");

        LoginResponse response = loginService.login(request);

        assertNotNull(response);

        verify(passwordEncoder)
                .matches(PASSWORD, ENCODED_PASSWORD);

        verify(jwtTokenProvider)
                .createAccessToken(USER_ID);
    }

    @Test
    @DisplayName("잘못된 비밀번호로 로그인할 수 없다")
    void wrongPasswordFails() {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .thenReturn(false);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> loginService.login(request)
        );

        assertEquals("LOGIN_FAILED", exception.getErrorCode());

        verifyNoInteractions(jwtTokenProvider);
    }

    @Test
    @DisplayName("존재하지 않는 이메일로 로그인할 수 없다")
    void unknownEmailFails() {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> loginService.login(request)
        );

        assertEquals("LOGIN_FAILED", exception.getErrorCode());

        verifyNoInteractions(
                passwordEncoder,
                jwtTokenProvider
        );
    }

    @Test
    @DisplayName("소셜 회원은 일반 로그인 방식으로 로그인할 수 없다")
    void socialUserCannotLoginWithPassword() {
        user.setPassword(null);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> loginService.login(request)
        );

        assertEquals("LOGIN_FAILED", exception.getErrorCode());

        verifyNoInteractions(
                passwordEncoder,
                jwtTokenProvider
        );

        assertNull(user.getPassword());
    }
}