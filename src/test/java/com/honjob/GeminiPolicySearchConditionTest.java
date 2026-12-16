package com.honjob;

import com.honjob.dto.GeminiPolicySearchConditionResponse;
import com.honjob.service.GeminiService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfSystemProperty(
        named = "external.api.test",
        matches = "true"
)
class GeminiPolicySearchConditionTest {
    @Autowired
    private GeminiService geminiService;

    @Test
    void extractPolicySearchConditionsTest() {
        String message = "경기도에 사는 25살 청년이 신청할 수 있는 온라인 취업 지원 정책 알려줘";

        GeminiPolicySearchConditionResponse response =
                geminiService.extractPolicySearchConditions(message);

        System.out.println(response);
    }
}
