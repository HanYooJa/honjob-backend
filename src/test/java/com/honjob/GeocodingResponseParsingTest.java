package com.honjob;

import com.honjob.dto.Coordinate;
import com.honjob.exception.ApiException;
import com.honjob.service.GeocodingService;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class GeocodingResponseParsingTest {

    private final GeocodingService geocodingService =
            new GeocodingService("test-id", "test-secret");

    private void assertInvalidResponse(String response) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> geocodingService.parseCoordinateResponse(response)
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getStatus()
        );

        assertEquals(
                "GEOCODING_RESPONSE_FORMAT_ERROR",
                exception.getErrorCode()
        );
    }

    @Test
    void validCoordinateTest() {
        Coordinate result =
                geocodingService.parseCoordinateResponse("""
                        {
                            "addresses": [
                                {
                                    "x": "126.9780",
                                    "y": "37.5665"
                                }
                            ]
                        }
                        """);

        assertNotNull(result);
        assertEquals(126.9780, result.getLongitude(), 0.000001);
        assertEquals(37.5665, result.getLatitude(), 0.000001);
    }

    @Test
    void emptyAddressesTest() {
        assertNull(
                geocodingService.parseCoordinateResponse("""
                        {"addresses": []}
                        """)
        );
    }

    @Test
    void nullResponseTest() {
        assertInvalidResponse(null);
    }

    @Test
    void blankResponseTest() {
        assertInvalidResponse("   ");
    }

    @Test
    void invalidJsonTest() {
        assertInvalidResponse("{invalid json}");
    }

    @Test
    void missingAddressesTest() {
        assertInvalidResponse("{}");
    }

    @Test
    void missingCoordinateTest() {
        assertInvalidResponse("""
                {
                    "addresses": [
                        {"x": "126.9780"}
                    ]
                }
                """);
    }

    @Test
    void invalidCoordinateTest() {
        assertInvalidResponse("""
                {
                    "addresses": [
                        {"x": "invalid", "y": "37.5665"}
                    ]
                }
                """);
    }

    @Test
    void outOfRangeCoordinateTest() {
        assertInvalidResponse("""
                {
                    "addresses": [
                        {"x": "200", "y": "100"}
                    ]
                }
                """);
    }

    @Test
    void nonFiniteCoordinateTest() {
        assertInvalidResponse("""
                {
                    "addresses": [
                        {"x": "NaN", "y": "37.5665"}
                    ]
                }
                """);
    }
}