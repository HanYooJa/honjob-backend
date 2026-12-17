package com.honjob.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.beans.factory.annotation.Value;

import jakarta.servlet.DispatcherType;

import java.util.List;

import com.honjob.jwt.JwtAuthenticationFilter;
import com.honjob.exception.JwtAuthenticationEntryPoint;
import com.honjob.exception.JwtAccessDeniedHandler;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            JwtAccessDeniedHandler jwtAccessDeniedHandler
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
        this.jwtAccessDeniedHandler = jwtAccessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http.csrf(csrf -> csrf.disable());

        http.cors(cors -> {
        });

        http.sessionManagement(session ->
                session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                )
        );

        http.exceptionHandling(exception ->
                exception
                        .authenticationEntryPoint(
                                jwtAuthenticationEntryPoint
                        )
                        .accessDeniedHandler(
                                jwtAccessDeniedHandler
                        )
        );

        http.authorizeHttpRequests(auth -> auth

                // 서버 내부 오류 처리 허용
                .dispatcherTypeMatchers(
                        DispatcherType.ERROR
                ).permitAll()

                // CORS 사전 요청 허용
                .requestMatchers(
                        HttpMethod.OPTIONS, "/**"
                ).permitAll()

                // 공개 인증 및 회원가입 API
                .requestMatchers(
                        HttpMethod.POST,
                        "/login",
                        "/users",
                        "/users/check-email",
                        "/users/password/forgot",
                        "/users/password/verify",
                        "/users/password/reset",
                        "/auth/google/nonce",
                        "/auth/google",
                        "/auth/google/signup",
                        "/auth/kakao/state",
                        "/auth/kakao",
                        "/auth/kakao/signup",
                        "/auth/naver/state",
                        "/auth/naver",
                        "/auth/naver/signup"
                ).permitAll()

                // 회원 전용 출퇴근 시간 계산 API
                .requestMatchers(
                        HttpMethod.GET,
                        "/jobs/commute-candidates"
                ).authenticated()

                // 공개 조회 API
                .requestMatchers(
                        HttpMethod.GET,
                        "/jobs",
                        "/jobs/{jobId}",
                        "/policies",
                        "/policies/{policyId}"
                ).permitAll()

                // 회원 전용 조회 API
                .requestMatchers(
                        HttpMethod.GET,
                        "/users/me",
                        "/favorites",
                        "/search-history",
                        "/certificates",
                        "/recommendations",
                        "/recommendations/commute-candidates",
                        "/resumes/me"
                ).authenticated()

                // 회원 전용 등록 및 AI 채팅 API
                .requestMatchers(
                        HttpMethod.POST,
                        "/favorites",
                        "/search-history",
                        "/certificates",
                        "/resumes/me",
                        "/ai/chat"
                ).authenticated()

                // 회원 전용 수정 API
                .requestMatchers(
                        HttpMethod.PUT,
                        "/certificates/{certificateId}",
                        "/resumes/me"
                ).authenticated()

                .requestMatchers(
                        HttpMethod.PATCH,
                        "/users/me"
                ).authenticated()

                // 회원 전용 삭제 API
                .requestMatchers(
                        HttpMethod.DELETE,
                        "/users/me",
                        "/favorites/{jobId}",
                        "/search-history/{searchHistoryId}",
                        "/certificates/{certificateId}",
                        "/resumes/me"
                ).authenticated()

                // 명시되지 않은 모든 요청 차단
                .anyRequest().denyAll()
        );

        http.addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.frontend-url}") String frontendUrl
    ) {

        CorsConfiguration configuration =
                new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of(frontendUrl)
        );

        configuration.setAllowedMethods(
                List.of(
                        "GET", "POST", "PUT",
                        "PATCH", "DELETE", "OPTIONS"
                )
        );

        configuration.setAllowedHeaders(
                List.of("*")
        );

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**", configuration
        );

        return source;
    }
}
