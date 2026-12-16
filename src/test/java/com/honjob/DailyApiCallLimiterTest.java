package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.DailyApiCallLimiter;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DailyApiCallLimiterTest {

    private static final ZoneId ZONE =
            ZoneId.of("Asia/Seoul");

    @Test
    void callsAreAllowedUntilDailyLimit() {

        DailyApiCallLimiter limiter =
                new DailyApiCallLimiter(
                        3,
                        Clock.system(ZONE)
                );

        assertDoesNotThrow(limiter::reserveApiCall);
        assertDoesNotThrow(limiter::reserveApiCall);
        assertDoesNotThrow(limiter::reserveApiCall);

        ApiException exception = assertThrows(
                ApiException.class,
                limiter::reserveApiCall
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

    @Test
    void dailyLimitResetsWhenDateChanges() {

        Clock clock = mock(Clock.class);

        when(clock.getZone()).thenReturn(ZONE);

        when(clock.instant()).thenReturn(
                Instant.parse("2026-12-15T14:59:59Z")
        );

        DailyApiCallLimiter limiter =
                new DailyApiCallLimiter(1, clock);

        assertDoesNotThrow(limiter::reserveApiCall);

        assertThrows(
                ApiException.class,
                limiter::reserveApiCall
        );

        when(clock.instant()).thenReturn(
                Instant.parse("2026-12-15T15:00:00Z")
        );

        assertDoesNotThrow(limiter::reserveApiCall);

        assertThrows(
                ApiException.class,
                limiter::reserveApiCall
        );
    }

    @Test
    void concurrentCallsDoNotExceedDailyLimit() {

        DailyApiCallLimiter limiter =
                new DailyApiCallLimiter(
                        30,
                        Clock.fixed(
                                Instant.parse("2026-12-15T03:00:00Z"),
                                ZONE
                        )
                );

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger rejectedCount = new AtomicInteger();

        IntStream.range(0, 100)
                .parallel()
                .forEach(i -> {
                    try {
                        limiter.reserveApiCall();
                        successCount.incrementAndGet();
                    } catch (ApiException exception) {
                        assertEquals(
                                "TRANSIT_API_LIMIT_EXCEEDED",
                                exception.getErrorCode()
                        );

                        rejectedCount.incrementAndGet();
                    }
                });

        assertEquals(30, successCount.get());
        assertEquals(70, rejectedCount.get());
    }
}