package com.honjob;

import com.honjob.jwt.JwtAuthenticationFilter;
import com.honjob.jwt.JwtTokenProvider;
import com.honjob.repository.UserRepository;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    private final Long userId = 1L;
    private final String token = "test-token";

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        request.setRequestURI("/users/me");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticateExistingUser() throws Exception {
        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtTokenProvider.getUserId(token))
                .thenReturn(userId);

        when(userRepository.existsById(userId))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertEquals(userId, authentication.getPrincipal());

        verify(userRepository).existsById(userId);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void rejectDeletedUser() throws Exception {
        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtTokenProvider.getUserId(token))
                .thenReturn(userId);

        when(userRepository.existsById(userId))
                .thenReturn(false);

        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verify(userRepository).existsById(userId);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void rejectInvalidToken() throws Exception {
        request.addHeader(
                "Authorization",
                "Bearer " + token
        );

        when(jwtTokenProvider.getUserId(token))
                .thenThrow(new JwtException("Invalid token"));

        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verifyNoInteractions(userRepository);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void continueWithoutAuthorizationHeader() throws Exception {
        jwtAuthenticationFilter.doFilter(
                request,
                response,
                filterChain
        );

        assertNull(
                SecurityContextHolder.getContext()
                        .getAuthentication()
        );

        verifyNoInteractions(
                jwtTokenProvider,
                userRepository
        );

        verify(filterChain).doFilter(request, response);
    }
}