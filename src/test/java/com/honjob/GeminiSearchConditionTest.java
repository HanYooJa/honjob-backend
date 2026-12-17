package com.honjob;

import com.honjob.dto.GeminiSearchConditionResponse;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class GeminiSearchConditionTest {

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
