package com.honjob;

import com.honjob.service.ChatConditionService;
import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.dto.GeminiPolicySearchConditionResponse;
import com.honjob.dto.AiChatHistoryMessage;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatConditionServiceTest {

    private final ChatConditionService service =
            new ChatConditionService();

    @Test
    void classifiesJobSearchIntent() {
        assertEquals(
                "JOB_SEARCH",
                service.classifyIntent("서울 신입 백엔드 공고 찾아줘")
        );
    }

    @Test
    void classifiesPolicySearchIntent() {
        assertEquals(
                "POLICY_SEARCH",
                service.classifyIntent("고양시 청년정책 알려줘")
        );
    }

    @Test
    void classifiesGeneralIntent() {
        assertEquals(
                "GENERAL",
                service.classifyIntent("안녕하세요")
        );
    }

    @Test
    void extractsJobSearchConditions() {
        GeminiSearchConditionResponse result =
                service.extractSearchConditions(
                        "서울 신입 백엔드 정규직 정보처리기사 출퇴근 60분 이내"
                );

        assertEquals("백엔드", result.keyword());
        assertEquals("서울", result.location());
        assertEquals("개발", result.jobCategory());
        assertEquals("신입", result.careerType());
        assertEquals("정규직", result.employmentType());
        assertEquals("정보처리기사", result.certificate());
        assertEquals(60, result.maxCommuteTime());
    }

    @Test
    void convertsHoursToMinutes() {
        GeminiSearchConditionResponse result =
                service.extractSearchConditions(
                        "출퇴근 1시간 30분 이내 공고"
                );

        assertEquals(90, result.maxCommuteTime());
    }

    @Test
    void extractsPolicySearchConditions() {
        GeminiPolicySearchConditionResponse result =
                service.extractPolicySearchConditions(
                        "고양시 24살 청년 온라인 신청 정책 알려줘"
                );

        assertNull(result.keyword());
        assertEquals("고양시", result.region());
        assertEquals(24, result.age());
        assertEquals("ONLINE", result.applicationType());
    }

    @Test
    void returnsNullForUnspecifiedConditions() {
        GeminiSearchConditionResponse result =
                service.extractSearchConditions("채용공고 찾아줘");

        assertNull(result.keyword());
        assertNull(result.location());
        assertNull(result.jobCategory());
        assertNull(result.careerType());
        assertNull(result.employmentType());
        assertNull(result.certificate());
        assertNull(result.maxCommuteTime());
    }

    @Test
    void handlesNullMessage() {
        assertEquals("GENERAL", service.classifyIntent(null));
    }

    @Test
    void classifiesFollowUpJobSearch() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user", "서울 신입 백엔드 공고 찾아줘"
                )
        );

        assertEquals(
                "JOB_SEARCH",
                service.classifyIntent("60분 이내로 찾아줘", history)
        );
    }

    @Test
    void preservesPreviousJobSearchConditions() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user", "서울 신입 백엔드 공고 찾아줘"
                ),
                new AiChatHistoryMessage(
                        "assistant", "채용공고를 찾았습니다."
                )
        );

        GeminiSearchConditionResponse result =
                service.extractSearchConditions(
                        "60분 이내로 찾아줘", history
                );

        assertEquals("서울", result.location());
        assertEquals("신입", result.careerType());
        assertEquals("백엔드", result.keyword());
        assertEquals("개발", result.jobCategory());
        assertEquals(60, result.maxCommuteTime());
    }

    @Test
    void overridesPreviousJobLocation() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user", "서울 신입 백엔드 공고 찾아줘"
                ),
                new AiChatHistoryMessage(
                        "user", "60분 이내로 찾아줘"
                )
        );

        GeminiSearchConditionResponse result =
                service.extractSearchConditions(
                        "경기도로 바꿔줘", history
                );

        assertEquals("경기", result.location());
        assertEquals("신입", result.careerType());
        assertEquals("백엔드", result.keyword());
        assertEquals(60, result.maxCommuteTime());
    }

    @Test
    void preservesPreviousPolicySearchConditions() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user", "고양시 24살 청년정책 알려줘"
                )
        );

        GeminiPolicySearchConditionResponse result =
                service.extractPolicySearchConditions(
                        "온라인 신청 조건으로 바꿔줘", history
                );

        assertEquals("고양시", result.region());
        assertEquals(24, result.age());
        assertEquals("ONLINE", result.applicationType());
    }

    @Test
    void doesNotMixJobAndPolicyConditions() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user", "서울 신입 백엔드 공고 찾아줘"
                )
        );

        GeminiPolicySearchConditionResponse result =
                service.extractPolicySearchConditions(
                        "청년정책 조건으로 바꿔줘", history
                );

        assertNull(result.region());
        assertNull(result.keyword());
        assertNull(result.age());
    }

    @Test
    void preservesPolicyConditionsWhenChangingApplicationType() {
        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user",
                        "고양시에 거주하는 24살 청년이 신청할 수 있는 청년정책 알려줘"
                )
        );

        String message = "온라인으로 신청할 수 있는 것만 알려줘";

        assertEquals(
                "POLICY_SEARCH",
                service.classifyIntent(message, history)
        );

        GeminiPolicySearchConditionResponse result =
                service.extractPolicySearchConditions(message, history);

        assertEquals("고양시", result.region());
        assertEquals(24, result.age());
        assertEquals("ONLINE", result.applicationType());
    }
}
