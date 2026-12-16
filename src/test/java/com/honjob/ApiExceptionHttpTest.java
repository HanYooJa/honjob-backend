package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.exception.GlobalExceptionHandler;
import com.honjob.controller.UserController;
import com.honjob.dto.UserUpdateRequest;
import com.honjob.service.UserService;
import com.honjob.controller.CertificateController;
import com.honjob.controller.FavoriteController;
import com.honjob.controller.SearchHistoryController;
import com.honjob.dto.CertificateRequest;
import com.honjob.service.CertificateService;
import com.honjob.service.FavoriteService;
import com.honjob.service.SearchHistoryService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import org.junit.jupiter.api.AfterEach;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

class ApiExceptionHttpTest {
    @Test
    void invalidChatIntentReturnsHttp400() throws Exception {

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(get("/test/invalid-chat-intent"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_CHAT_INTENT"))
                .andExpect(jsonPath("$.message")
                        .value("지원하지 않는 질문 유형입니다."));
    }

    @Test
    void invalidPhoneNumberReturnsHttp400() throws Exception {

        UserService userService = mock(UserService.class);

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(patch("/users/me")
                        .principal(new UsernamePasswordAuthenticationToken(
                                1L, null, List.of()
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "phoneNumber": "010-1234-567"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(userService);
    }

    @Test
    void phoneNumberWithLettersReturnsHttp400() throws Exception {

        UserService userService = mock(UserService.class);

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(patch("/users/me")
                        .principal(new UsernamePasswordAuthenticationToken(
                                1L, null, List.of()
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "phoneNumber": "abcdefghijk"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(userService);
    }

    @Test
    void socialEmailChangeReturnsHttp400() throws Exception {

        UserService userService = mock(UserService.class);

        when(userService.updateMyInfo(
                eq(1L), any(UserUpdateRequest.class)
        )).thenThrow(new ApiException(
                HttpStatus.BAD_REQUEST,
                "SOCIAL_EMAIL_CHANGE_NOT_ALLOWED",
                "소셜 로그인 회원은 이메일을 변경할 수 없습니다."
        ));

        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        mockMvc.perform(patch("/users/me")
                        .principal(new UsernamePasswordAuthenticationToken(
                                1L, null, List.of()
                        ))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "changed@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("SOCIAL_EMAIL_CHANGE_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message")
                        .value("소셜 로그인 회원은 이메일을 변경할 수 없습니다."));

        verify(userService).updateMyInfo(
                eq(1L), any(UserUpdateRequest.class)
        );
    }

    private UsernamePasswordAuthenticationToken authenticatedUser() {
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        1L, null, List.of()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        return authentication;
    }

    private MockMvc createMockMvc(Object controller) {
        return MockMvcBuilders
                .standaloneSetup(controller)
                .setCustomArgumentResolvers(
                        new AuthenticationPrincipalArgumentResolver()
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void missingCertificateFieldsReturnsHttp400() throws Exception {
        CertificateService service = mock(CertificateService.class);

        MockMvc mockMvc = createMockMvc(
                new CertificateController(service));

        mockMvc.perform(post("/certificates")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }

    @Test
    void invalidCertificateExpirationReturnsHttp400() throws Exception {
        CertificateService service = mock(CertificateService.class);

        MockMvc mockMvc = createMockMvc(
                new CertificateController(service));

        mockMvc.perform(post("/certificates")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "정보처리기사",
                                    "issuedBy": "한국산업인력공단",
                                    "issuedAt": "2025-06-01",
                                    "expiresAt": "2025-05-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }

    @Test
    void negativeFavoriteJobIdReturnsHttp400() throws Exception {
        FavoriteService service = mock(FavoriteService.class);

        MockMvc mockMvc = createMockMvc(
                new FavoriteController(service));

        mockMvc.perform(post("/favorites")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "jobId": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }

    @Test
    void longSearchKeywordReturnsHttp400() throws Exception {
        SearchHistoryService service =
                mock(SearchHistoryService.class);

        MockMvc mockMvc = createMockMvc(
                new SearchHistoryController(service));

        mockMvc.perform(post("/search-history")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "keyword": "%s"
                                }
                                """.formatted("가".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }

    @Test
    void zeroSearchHistoryCommuteTimeReturnsHttp400() throws Exception {
        SearchHistoryService service =
                mock(SearchHistoryService.class);

        MockMvc mockMvc = createMockMvc(
                new SearchHistoryController(service));

        mockMvc.perform(post("/search-history")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "filters": {
                                        "maxCommuteTime": 0
                                    }
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }

    @Test
    void updateOtherUsersCertificateReturnsHttp404() throws Exception {
        CertificateService service = mock(CertificateService.class);

        doThrow(new ApiException(
                HttpStatus.NOT_FOUND,
                "CERTIFICATE_NOT_FOUND",
                "자격증을 찾을 수 없습니다."
        )).when(service).updateCertificate(
                eq(1L), eq(10L), any(CertificateRequest.class)
        );

        MockMvc mockMvc = createMockMvc(
                new CertificateController(service));

        mockMvc.perform(put("/certificates/10")
                        .principal(authenticatedUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "정보처리기사",
                                    "issuedBy": "한국산업인력공단",
                                    "issuedAt": "2025-06-01"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("CERTIFICATE_NOT_FOUND"));

        verify(service).updateCertificate(
                eq(1L), eq(10L), any(CertificateRequest.class));
    }

    @Test
    void deleteOtherUsersCertificateReturnsHttp404() throws Exception {
        CertificateService service = mock(CertificateService.class);

        doThrow(new ApiException(
                HttpStatus.NOT_FOUND,
                "CERTIFICATE_NOT_FOUND",
                "자격증을 찾을 수 없습니다."
        )).when(service).deleteCertificate(1L, 10L);

        MockMvc mockMvc = createMockMvc(
                new CertificateController(service));

        mockMvc.perform(delete("/certificates/10")
                        .principal(authenticatedUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("CERTIFICATE_NOT_FOUND"));

        verify(service).deleteCertificate(1L, 10L);
    }

    @Test
    void deleteOtherUsersFavoriteReturnsHttp404() throws Exception {
        FavoriteService service = mock(FavoriteService.class);

        doThrow(new ApiException(
                HttpStatus.NOT_FOUND,
                "FAVORITE_NOT_FOUND",
                "즐겨찾기를 찾을 수 없습니다."
        )).when(service).deleteFavorite(1L, 10L);

        MockMvc mockMvc = createMockMvc(
                new FavoriteController(service));

        mockMvc.perform(delete("/favorites/10")
                        .principal(authenticatedUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("FAVORITE_NOT_FOUND"));

        verify(service).deleteFavorite(1L, 10L);
    }

    @Test
    void deleteOtherUsersSearchHistoryReturnsHttp404() throws Exception {
        SearchHistoryService service =
                mock(SearchHistoryService.class);

        doThrow(new ApiException(
                HttpStatus.NOT_FOUND,
                "SEARCH_HISTORY_NOT_FOUND",
                "검색 기록을 찾을 수 없습니다."
        )).when(service).deleteSearchHistory(1L, 10L);

        MockMvc mockMvc = createMockMvc(
                new SearchHistoryController(service));

        mockMvc.perform(delete("/search-history/10")
                        .principal(authenticatedUser()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("SEARCH_HISTORY_NOT_FOUND"));

        verify(service).deleteSearchHistory(1L, 10L);
    }

    @org.springframework.web.bind.annotation.RestController
    static class TestController {

        @org.springframework.web.bind.annotation.GetMapping(
                "/test/invalid-chat-intent")
        public void throwApiException() {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CHAT_INTENT",
                    "지원하지 않는 질문 유형입니다."
            );
        }
    }
}
