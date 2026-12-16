package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.TransitService;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class TransitResponseParsingTest {

    private final TransitService transitService =
            new TransitService("test-api-key", 30);

    private void assertInvalidResponse(String response) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> transitService.parseTransitResponse(response)
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getStatus()
        );

        assertEquals(
                "TRANSIT_RESPONSE_FORMAT_ERROR",
                exception.getErrorCode()
        );
    }

    @Test
    void shortestTransitTimeTest() {
        Integer result = transitService.parseTransitResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {"totalTime": 60}},
                            {"info": {"totalTime": 39}},
                            {"info": {"totalTime": 45}}
                        ]
                    }
                }
                """);

        assertEquals(39, result);
    }

    @Test
    void emptyPathTest() {
        assertNull(
                transitService.parseTransitResponse("""
                        {"result": {"path": []}}
                        """)
        );
    }

    @Test
    void noRouteErrorObjectTest() {
        assertNull(
                transitService.parseTransitResponse("""
                        {"error": {"code": "-99"}}
                        """)
        );
    }

    @Test
    void noRouteErrorArrayTest() {
        assertNull(
                transitService.parseTransitResponse("""
                        {"error": [{"code": -99}]}
                        """)
        );
    }

    @Test
    void externalApiErrorTest() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> transitService.parseTransitResponse("""
                        {"error": {"code": "500"}}
                        """)
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getStatus()
        );

        assertEquals(
                "TRANSIT_API_ERROR",
                exception.getErrorCode()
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
    void missingPathTest() {
        assertInvalidResponse("{}");
    }

    @Test
    void missingTotalTimeTest() {
        assertInvalidResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {}}
                        ]
                    }
                }
                """);
    }

    @Test
    void zeroTotalTimeTest() {
        assertInvalidResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {"totalTime": 0}}
                        ]
                    }
                }
                """);
    }

    @Test
    void negativeTotalTimeTest() {
        assertInvalidResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {"totalTime": -10}}
                        ]
                    }
                }
                """);
    }

    @Test
    void invalidTotalTimeTypeTest() {
        assertInvalidResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {"totalTime": "invalid"}}
                        ]
                    }
                }
                """);
    }

    @Test
    void mixedValidAndInvalidRoutesTest() {
        Integer result = transitService.parseTransitResponse("""
                {
                    "result": {
                        "path": [
                            {"info": {"totalTime": 0}},
                            {"info": {"totalTime": -10}},
                            {"info": {}},
                            {"info": {"totalTime": 45}},
                            {"info": {"totalTime": 39}}
                        ]
                    }
                }
                """);

        assertEquals(39, result);
    }
}