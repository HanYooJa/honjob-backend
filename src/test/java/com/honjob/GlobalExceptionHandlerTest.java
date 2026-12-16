package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.exception.ErrorResponse;
import com.honjob.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    @Test
    void handleInvalidChatIntentTest() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ApiException exception = new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CHAT_INTENT",
                "지원하지 않는 질문 유형입니다."
        );

        ResponseEntity<ErrorResponse> response =
                handler.handleApiException(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isSuccess());
        assertEquals(
                "INVALID_CHAT_INTENT",
                response.getBody().getErrorCode()
        );
        assertEquals(
                "지원하지 않는 질문 유형입니다.",
                response.getBody().getMessage()
        );
    }
}
