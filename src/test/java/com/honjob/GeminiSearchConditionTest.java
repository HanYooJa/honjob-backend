package com.honjob;

import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.service.GeminiService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class GeminiSearchConditionTest {

    @Autowired
    private GeminiService geminiService;

    @Test
    @EnabledIfSystemProperty(
            named = "external.api.test",
            matches = "true"
    )
    void extractSearchConditionsTest() {
        String message = "서울에 있는 신입 Java 웹 개발자 채용공고 중 대중교통으로 1시간 이내인 곳 찾아줘";

        GeminiSearchConditionResponse response =
                geminiService.extractSearchConditions(message);

        System.out.println(response);
    }

    @Test
    void searchConditionJsonParsingTest() {
        String json = """
            {
              "keyword": "Java",
              "location": "서울",
              "jobCategory": "웹 개발자",
              "careerType": "신입",
              "employmentType": null,
              "maxCommuteTime": 60
            }
            """;

        JsonMapper jsonMapper = new JsonMapper();

        GeminiSearchConditionResponse response =
                jsonMapper.readValue(
                        json,
                        GeminiSearchConditionResponse.class
                );

        assertEquals("Java", response.keyword());
        assertEquals("서울", response.location());
        assertEquals("웹 개발자", response.jobCategory());
        assertEquals("신입", response.careerType());
        assertNull(response.employmentType());
        assertEquals(60, response.maxCommuteTime());

        System.out.println(response);
    }

    @Test
    void geminiResponseParsingTest() {
        String responseJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\\"keyword\\":\\"Java\\",\\"location\\":\\"서울\\",\\"jobCategory\\":\\"웹 개발자\\",\\"careerType\\":\\"신입\\",\\"employmentType\\":null,\\"maxCommuteTime\\":60}"
                      }
                    ]
                  }
                }
              ]
            }
            """;

        JsonMapper jsonMapper = new JsonMapper();
        var root = jsonMapper.readTree(responseJson);

        String text = root.path("candidates")
                .path(0)
                .path("content")
                .path("parts")
                .path(0)
                .path("text")
                .asText()
                .trim();

        GeminiSearchConditionResponse response =
                jsonMapper.readValue(
                        text,
                        GeminiSearchConditionResponse.class
                );

        assertEquals("Java", response.keyword());
        assertEquals("서울", response.location());
        assertEquals("웹 개발자", response.jobCategory());
        assertEquals("신입", response.careerType());
        assertNull(response.employmentType());
        assertEquals(60, response.maxCommuteTime());

        System.out.println(response);
    }
}
