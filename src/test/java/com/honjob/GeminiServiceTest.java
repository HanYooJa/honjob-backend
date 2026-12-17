package com.honjob;

import com.honjob.service.GeminiService;
import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.exception.ApiException;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class GeminiServiceTest {

    @Autowired
    private GeminiService geminiService;

    @Test
    @EnabledIfSystemProperty(
            named = "external.api.test",
            matches = "true"
    )
    void generateSafeAnswerTest() {
        String response = geminiService.generateSafeAnswer(
                GeminiService.SafeQuestion.INTERVIEW
        );

        assertNotNull(response);
        assertFalse(response.isBlank());

        System.out.println(response);
    }

    @Test
    void parseSearchConditionsValidJsonTest() {
        String json = """
                {
                    "keyword": "Java",
                    "location": "서울",
                    "jobCategory": "개발",
                    "careerType": "신입",
                    "employmentType": null,
                    "maxCommuteTime": 60
                }
                """;

        GeminiSearchConditionResponse result =
                geminiService.parseSearchConditions(json);

        assertEquals("Java", result.keyword());
        assertEquals("서울", result.location());
        assertEquals("개발", result.jobCategory());
        assertEquals("신입", result.careerType());
        assertNull(result.employmentType());
        assertEquals(60, result.maxCommuteTime());
    }

    @Test
    void parseSearchConditionsInvalidJsonTest() {
        String invalidJson = """
                {
                    "keyword": "Java",
                    "location": "경기도",
                """;

        ApiException exception = assertThrows(
                ApiException.class,
                () -> geminiService.parseSearchConditions(invalidJson)
        );

        assertEquals(
                "AI_RESPONSE_FORMAT_ERROR",
                exception.getErrorCode()
        );
    }

    private void assertInvalidSearchConditions(String json) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> geminiService.parseSearchConditions(json)
        );

        assertEquals(
                "AI_RESPONSE_FORMAT_ERROR",
                exception.getErrorCode()
        );
    }

    @Test
    void parseSearchConditionsNullTest() {
        assertInvalidSearchConditions(null);
    }

    @Test
    void parseSearchConditionsEmptyTest() {
        assertInvalidSearchConditions("");
    }

    @Test
    void parseSearchConditionsBlankTest() {
        assertInvalidSearchConditions("   ");
    }

    @Test
    void parseSearchConditionsNullJsonTest() {
        assertInvalidSearchConditions("null");
    }
}
