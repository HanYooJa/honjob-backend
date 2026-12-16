package com.honjob.service;

import com.honjob.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.LocalDate;

public class DailyApiCallLimiter {

    private final int dailyCallLimit;
    private final Clock clock;

    private LocalDate currentDate;
    private int dailyCallCount = 0;

    public DailyApiCallLimiter(
            int dailyCallLimit,
            Clock clock
    ) {
        this.dailyCallLimit = dailyCallLimit;
        this.clock = clock;
        this.currentDate = LocalDate.now(clock);
    }

    public synchronized void reserveApiCall() {

        LocalDate today = LocalDate.now(clock);

        if (!today.equals(currentDate)) {
            currentDate = today;
            dailyCallCount = 0;
        }

        if (dailyCallCount >= dailyCallLimit) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "TRANSIT_API_LIMIT_EXCEEDED",
                    "오늘의 대중교통 이동시간 조회 한도를 초과했습니다. 내일 다시 이용해 주세요."
            );
        }

        dailyCallCount++;
    }
}