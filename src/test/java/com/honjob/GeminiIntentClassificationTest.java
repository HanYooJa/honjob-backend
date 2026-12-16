package com.honjob;

import com.honjob.service.GeminiService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "external.api.test", matches = "true")
public class GeminiIntentClassificationTest {

    private final GeminiService geminiService =
            new GeminiService(System.getenv("GEMINI_API_KEY"));

    @Test
    void jobSearchTest() {
        String result = geminiService.classifyIntent(
                "서울에 있는 Java 개발자 채용공고 찾아줘"
        );

        System.out.println("JOB_SEARCH 분류 결과: " + result);
        assertEquals("JOB_SEARCH", result);
    }

    @Test
    void policySearchTest() {
        String result = geminiService.classifyIntent(
                "경기도 청년 취업 지원 정책 알려줘"
        );

        System.out.println("POLICY_SEARCH 분류 결과: " + result);
        assertEquals("POLICY_SEARCH", result);
    }

    @Test
    void generalTest() {
        String result = geminiService.classifyIntent(
                "HonJob에서는 어떤 기능을 사용할 수 있어?"
        );

        System.out.println("GENERAL 분류 결과: " + result);
        assertEquals("GENERAL", result);
    }
}
