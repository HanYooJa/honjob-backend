package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.TransitService;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class TransitServiceRateLimitTest {

    @Test
    void exhaustedDailyLimitBlocksApiCall() {

        TransitService transitService =
                new TransitService("test-api-key", 0);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> transitService.getTransitTime(
                        127.105216,
                        37.3595033,
                        127.027621,
                        37.497942
                )
        );

        assertEquals(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getStatus()
        );

        assertEquals(
                "TRANSIT_API_LIMIT_EXCEEDED",
                exception.getErrorCode()
        );
    }
}