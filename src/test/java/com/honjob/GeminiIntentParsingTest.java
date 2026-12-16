package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.GeminiService;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GeminiIntentParsingTest {
    private final GeminiService geminiService = new GeminiService("test-key");

    private String createResponse(String intent) {
        return """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "%s"
                          }
                        ]
                      }
                    }
                  ]
                }
                """.formatted(intent);
    }

    @Test
    void jobSearchTest() {
        String result = geminiService.parseIntentResponse(
                createResponse("JOB_SEARCH")
        );

        assertEquals("JOB_SEARCH", result);
    }

    @Test
    void policySearchTest() {
        String result = geminiService.parseIntentResponse(
                createResponse("POLICY_SEARCH")
        );

        assertEquals("POLICY_SEARCH", result);
    }

    @Test
    void generalTest() {
        String result = geminiService.parseIntentResponse(
                createResponse("GENERAL")
        );

        assertEquals("GENERAL", result);
    }

    @Test
    void invalidIntentTest() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> geminiService.parseIntentResponse(
                        createResponse("UNKNOWN")
                )
        );

        assertEquals(
                "AI_INTENT_CLASSIFICATION_ERROR",
                exception.getErrorCode()
        );
    }

    private void assertInvalidResponse(String response) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> geminiService.parseIntentResponse(response)
        );

        assertEquals(
                "AI_RESPONSE_FORMAT_ERROR",
                exception.getErrorCode()
        );
    }

    @Test
    void nullResponseTest() {
        assertInvalidResponse(null);
    }

    @Test
    void emptyResponseTest() {
        assertInvalidResponse("");
    }

    @Test
    void blankResponseTest() {
        assertInvalidResponse("   ");
    }

    @Test
    void invalidJsonResponseTest() {
        assertInvalidResponse("{invalid json}");
    }

    @Test
    void nullJsonResponseTest() {
        assertInvalidResponse("null");
    }

    @Test
    void missingCandidatesTest() {
        assertInvalidResponse("{}");
    }

    @Test
    void emptyCandidatesTest() {
        assertInvalidResponse("""
                {"candidates": []}
                """);
    }

    @Test
    void missingTextTest() {
        assertInvalidResponse("""
                {
                    "candidates": [
                        {
                            "content": {
                                "parts": [{}]
                            }
                        }
                    ]
                }
                """);
    }

    @Test
    void blankTextTest() {
        assertInvalidResponse(createResponse("   "));
    }

    @Test
    void invalidTextTypeTest() {
        assertInvalidResponse("""
                {
                    "candidates": [
                        {
                            "content": {
                                "parts": [
                                    {"text": 123}
                                ]
                            }
                        }
                    ]
                }
                """);
    }
}
