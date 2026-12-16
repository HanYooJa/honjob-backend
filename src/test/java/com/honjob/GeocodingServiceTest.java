package com.honjob;

import com.honjob.service.GeocodingService;
import com.honjob.dto.Coordinate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfSystemProperty(
        named = "external.api.test",
        matches = "true"
)
class GeocodingServiceTest {

    @Autowired
    private GeocodingService geocodingService;

    @Test
    void geocodingTest() {
        Coordinate result = geocodingService.getCoordinate(
                "서울특별시 중구 세종대로 110"
        );

        assertNotNull(result, "출발지 주소의 좌표를 찾지 못했습니다.");

        System.out.println("latitude = " + result.getLatitude());
        System.out.println("longitude = " + result.getLongitude());
    }
}
