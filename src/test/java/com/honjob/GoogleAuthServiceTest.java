package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.GoogleAuthService;
import com.honjob.service.GoogleNonceService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.client.ResourceAccessException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GoogleAuthServiceTest {

    private JwtDecoder jwtDecoder;
    private GoogleNonceService googleNonceService;
    private GoogleAuthService googleAuthService;

    @BeforeEach
    void setUp() {
        jwtDecoder = mock(JwtDecoder.class);
        googleNonceService = mock(GoogleNonceService.class);

        googleAuthService = new GoogleAuthService(
                jwtDecoder,
                googleNonceService
        );
    }

    @Test
    void nullTokenTest() {
        assertAuthError(
                null,
                HttpStatus.UNAUTHORIZED,
                "INVALID_GOOGLE_TOKEN"
        );

        verifyNoInteractions(jwtDecoder);
    }

    @Test
    void blankTokenTest() {
        assertAuthError(
                " ",
                HttpStatus.UNAUTHORIZED,
                "INVALID_GOOGLE_TOKEN"
        );

        verifyNoInteractions(jwtDecoder);
    }

    @Test
    void invalidTokenTest() {
        when(jwtDecoder.decode("test-token"))
                .thenThrow(new JwtException("Invalid token"));

        assertAuthError(
                "test-token",
                HttpStatus.UNAUTHORIZED,
                "INVALID_GOOGLE_TOKEN"
        );
    }

    @Test
    void connectionErrorTest() {
        when(jwtDecoder.decode("test-token"))
                .thenThrow(
                        new ResourceAccessException(
                                "Connection failed"
                        )
                );

        assertAuthError(
                "test-token",
                HttpStatus.SERVICE_UNAVAILABLE,
                "GOOGLE_CONNECTION_ERROR"
        );
    }

    @Test
    void wrappedConnectionErrorTest() {
        when(jwtDecoder.decode("test-token"))
                .thenThrow(
                        new JwtException(
                                "JWT decoding failed",
                                new ResourceAccessException(
                                        "Connection failed"
                                )
                        )
                );

        assertAuthError(
                "test-token",
                HttpStatus.SERVICE_UNAVAILABLE,
                "GOOGLE_CONNECTION_ERROR"
        );
    }

    private void assertAuthError(
            String idToken,
            HttpStatus expectedStatus,
            String expectedErrorCode
    ) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> googleAuthService.verifyIdToken(
                        idToken,
                        "test-browser-token"
                )
        );

        assertEquals(expectedStatus, exception.getStatus());
        assertEquals(expectedErrorCode, exception.getErrorCode());

        verifyNoInteractions(googleNonceService);
    }
}