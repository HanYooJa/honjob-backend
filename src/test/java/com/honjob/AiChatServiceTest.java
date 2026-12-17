package com.honjob;

import com.honjob.dto.AiChatResponse;
import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.dto.JobSearchResult;
import com.honjob.service.AiChatService;
import com.honjob.service.GeminiService;
import com.honjob.service.JobService;
import com.honjob.service.PolicyService;
import com.honjob.dto.GeminiPolicySearchConditionResponse;
import com.honjob.entity.Policy;
import com.honjob.exception.ApiException;
import com.honjob.dto.AiChatHistoryMessage;
import com.honjob.service.ChatConditionService;
import com.honjob.dto.CommuteCandidateResponse;
import com.honjob.dto.CommuteCandidatesResponse;

import org.springframework.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AiChatServiceTest {

    @Mock
    private GeminiService geminiService;

    @Mock
    private JobService jobService;

    @Mock
    private PolicyService policyService;

    @Mock
    private ChatConditionService chatConditionService;

    private AiChatService aiChatService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        aiChatService = new AiChatService(
                geminiService,
                jobService,
                policyService,
                chatConditionService
        );
    }

    @Test
    void chatSearchSuccessTest() {
        Long userId = 6L;
        String message = "서울 신입 Java 개발자 채용공고 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        GeminiSearchConditionResponse conditions =
                new GeminiSearchConditionResponse(
                        "Java",
                        "서울",
                        null,
                        "신입",
                        null,
                        null,
                        null
                );

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(conditions);

        when(jobService.searchJobs(
                "Java",
                "서울",
                null,
                "신입",
                null,
                null,
                null,
                userId
        )).thenReturn(List.of(
                new JobSearchResult(
                        1L,
                        "Java 백엔드 개발자",
                        "테스트기업",
                        "서울 강남구",
                        "신입",
                        null,
                        "개발"
                )
        ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals(1, response.recommendations().size());
        assertEquals(
                "Java 백엔드 개발자",
                response.recommendations().get(0).title()
        );
        assertEquals(
                "신입",
                response.recommendations().get(0).careerType()
        );
        assertEquals(
                "검색 조건에 맞는 채용공고 1건을 찾았습니다.",
                response.answer()
        );

        verify(chatConditionService).extractSearchConditions(message, List.of());
        verify(jobService).searchJobs(
                "Java",
                "서울",
                null,
                "신입",
                null,
                null,
                null,
                userId
        );
    }

    @Test
    void chatSearchEmptyTest() {
        Long userId = 6L;
        String message = "부산 신입 개발자 채용공고 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        GeminiSearchConditionResponse conditions =
                new GeminiSearchConditionResponse(
                        "개발자",
                        "부산",
                        null,
                        "신입",
                        null,
                        null,
                        null
                );

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(conditions);

        when(jobService.searchJobs(
                "개발자",
                "부산",
                null,
                "신입",
                null,
                null,
                null,
                userId
        )).thenReturn(List.of());

        AiChatResponse response = aiChatService.chat(userId, message);

        assertTrue(response.recommendations().isEmpty());
        assertEquals(
                "검색 조건에 맞는 채용공고를 찾지 못했습니다.",
                response.answer()
        );
    }

    @Test
    void chatSearchWithCommuteTimeTest() {
        Long userId = 6L;
        String message = "서울 신입 Java 개발자 중 출퇴근 1시간 이내 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        GeminiSearchConditionResponse conditions =
                new GeminiSearchConditionResponse(
                        "Java",
                        "서울",
                        null,
                        "신입",
                        null,
                        null,
                        60
                );

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(conditions);

        when(jobService.getCommuteCandidates(
                "Java",
                "서울",
                null,
                "신입",
                null,
                null,
                userId
        )).thenReturn(new CommuteCandidatesResponse(
                37.5,
                127.0,
                List.of(
                        new CommuteCandidateResponse(
                                1L,
                                "Java 백엔드 개발자",
                                "테스트기업",
                                "서울 강남구",
                                "신입",
                                "정규직",
                                "개발",
                                null,
                                37.6,
                                127.1
                        )
                )
        ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("JOB_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertNotNull(response.commuteData());

        var commuteData = response.commuteData();

        assertEquals(60, commuteData.maxCommuteTime());
        assertEquals(37.5, commuteData.startLatitude());
        assertEquals(127.0, commuteData.startLongitude());
        assertEquals(1, commuteData.candidates().size());

        var candidate = commuteData.candidates().get(0);

        assertEquals(1L, candidate.job().jobId());
        assertEquals("Java 백엔드 개발자", candidate.job().title());
        assertNull(candidate.job().commuteTime());
        assertEquals(37.6, candidate.latitude());
        assertEquals(127.1, candidate.longitude());

        verify(jobService).getCommuteCandidates(
                "Java",
                "서울",
                null,
                "신입",
                null,
                null,
                userId
        );

        verifyNoMoreInteractions(jobService);
        verifyNoInteractions(geminiService, policyService);
    }

    @Test
    void chatSearchWithCommuteTimeEmptyTest() {
        Long userId = 6L;
        String message =
                "대중교통으로 출퇴근 1분 이내인 백엔드 개발자 채용공고 추천해줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        GeminiSearchConditionResponse conditions =
                new GeminiSearchConditionResponse(
                        "백엔드 개발자",
                        null,
                        null,
                        null,
                        null,
                        null,
                        1
                );

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(conditions);

        when(jobService.getCommuteCandidates(
                "백엔드 개발자",
                null,
                null,
                null,
                null,
                null,
                userId
        )).thenReturn(new CommuteCandidatesResponse(
                37.5,
                127.0,
                List.of()
        ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("JOB_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertNotNull(response.commuteData());
        assertEquals(1, response.commuteData().maxCommuteTime());
        assertTrue(response.commuteData().candidates().isEmpty());

        verify(chatConditionService)
                .extractSearchConditions(message, List.of());

        verify(jobService).getCommuteCandidates(
                "백엔드 개발자",
                null,
                null,
                null,
                null,
                null,
                userId
        );

        verifyNoMoreInteractions(jobService);
        verifyNoInteractions(geminiService, policyService);
    }

    @Test
    void chatGeneralTest() {
        Long userId = 6L;
        String message = "HonJob에서는 어떤 기능을 사용할 수 있어?";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("GENERAL");

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("GENERAL", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertTrue(response.policies().isEmpty());
        assertTrue(response.answer().contains("채용공고 검색"));
        assertTrue(response.answer().contains("청년정책 검색"));

        verify(chatConditionService).classifyIntent(message, List.of());

        verifyNoInteractions(geminiService, jobService, policyService);
    }

    @Test
    void chatGeneralWithHistoryTest() {
        Long userId = 6L;
        String message = "면접 준비 방법 알려줘";

        List<AiChatHistoryMessage> history = List.of(
                new AiChatHistoryMessage(
                        "user",
                        "취업 준비를 하고 있어"
                ),
                new AiChatHistoryMessage(
                        "assistant",
                        "어떤 도움이 필요하신가요?"
                )
        );

        String aiAnswer = "기업과 직무를 분석하고 예상 질문을 준비하세요.";

        when(chatConditionService.classifyIntent(message, history))
                .thenReturn("GENERAL");

        when(geminiService.generateSafeAnswer(
                GeminiService.SafeQuestion.INTERVIEW
        )).thenReturn(aiAnswer);

        AiChatResponse response = aiChatService.chat(
                userId,
                message,
                history
        );

        assertEquals("GENERAL", response.intent());
        assertEquals(aiAnswer, response.answer());
        assertTrue(response.recommendations().isEmpty());
        assertTrue(response.policies().isEmpty());

        verify(chatConditionService).classifyIntent(message, history);

        verify(geminiService).generateSafeAnswer(
                GeminiService.SafeQuestion.INTERVIEW
        );

        verifyNoMoreInteractions(geminiService);
        verifyNoInteractions(jobService, policyService);
    }

    @Test
    void chatPolicySearchTest() {
        Long userId = 6L;
        String message = "경기도 25세 청년 취업 지원 정책 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        GeminiPolicySearchConditionResponse conditions =
                new GeminiPolicySearchConditionResponse(
                        "취업",
                        "경기도",
                        25,
                        null
                );

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(conditions);

        Policy policy = new Policy();
        policy.setPolicyId(1L);
        policy.setPolicyName("청년 취업 지원 정책");
        policy.setDescription("청년 취업 지원");
        policy.setEligibility("25세 청년");
        policy.setSupportDetails("취업 지원 프로그램");

        when(policyService.getPolicies("취업", "경기도", 25, null))
                .thenReturn(List.of(policy));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertEquals(1, response.policies().size());
        assertEquals("청년 취업 지원 정책",
                response.policies().get(0).policyName());
        assertEquals("검색 조건에 맞는 청년정책 1건을 찾았습니다.",
                response.answer());

        verify(chatConditionService).extractPolicySearchConditions(message, List.of());
        verify(policyService).getPolicies("취업", "경기도", 25, null);
        verifyNoInteractions(jobService);
    }

    @Test
    void chatPolicySearchEmptyTest() {
        Long userId = 6L;
        String message = "제주도 70세 청년 취업 지원 정책 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        GeminiPolicySearchConditionResponse conditions =
                new GeminiPolicySearchConditionResponse(
                        "취업",
                        "제주도",
                        70,
                        null
                );

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(conditions);

        when(policyService.getPolicies("취업", "제주도", 70, null))
                .thenReturn(List.of());

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertTrue(response.policies().isEmpty());
        assertEquals(
                "검색 조건에 맞는 청년정책을 찾지 못했습니다.",
                response.answer()
        );

        verify(chatConditionService).classifyIntent(message, List.of());
        verify(chatConditionService).extractPolicySearchConditions(message, List.of());
        verify(policyService).getPolicies("취업", "제주도", 70, null);
        verifyNoInteractions(jobService);
    }

    @Test
    void chatPolicyApplicationStatusTest() {
        Long userId = 6L;
        String message = "청년정책 찾아줘";
        LocalDate today = LocalDate.now();

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        null, null, null, null
                ));

        Policy upcoming = new Policy();
        upcoming.setPolicyId(1L);
        upcoming.setPolicyName("신청 예정 정책");
        upcoming.setApplicationStart(today.plusDays(5));
        upcoming.setApplicationEnd(today.plusDays(30));

        Policy open = new Policy();
        open.setPolicyId(2L);
        open.setPolicyName("신청 중 정책");
        open.setApplicationStart(today.minusDays(5));
        open.setApplicationEnd(today.plusDays(5));

        Policy closed = new Policy();
        closed.setPolicyId(3L);
        closed.setPolicyName("신청 마감 정책");
        closed.setApplicationStart(today.minusDays(30));
        closed.setApplicationEnd(today.minusDays(5));

        Policy unknown = new Policy();
        unknown.setPolicyId(4L);
        unknown.setPolicyName("기간 미정 정책");

        when(policyService.getPolicies(null, null, null, null))
                .thenReturn(List.of(upcoming, open, closed, unknown));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertEquals(4, response.policies().size());

        assertEquals("UPCOMING",
                response.policies().get(0).applicationStatus());
        assertEquals("OPEN",
                response.policies().get(1).applicationStatus());
        assertEquals("CLOSED",
                response.policies().get(2).applicationStatus());
        assertEquals("UNKNOWN",
                response.policies().get(3).applicationStatus());

        verify(policyService).getPolicies(null, null, null, null);
        verifyNoInteractions(jobService);
    }

    @Test
    void chatPolicyApplicationDateBoundaryTest() {
        Long userId = 6L;
        String message = "청년정책 신청 기간 알려줘";
        LocalDate today = LocalDate.now();

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        null, null, null, null
                ));

        Policy startToday = new Policy();
        startToday.setPolicyId(1L);
        startToday.setPolicyName("오늘 신청 시작");
        startToday.setApplicationStart(today);
        startToday.setApplicationEnd(today.plusDays(10));

        Policy endToday = new Policy();
        endToday.setPolicyId(2L);
        endToday.setPolicyName("오늘 신청 마감");
        endToday.setApplicationStart(today.minusDays(10));
        endToday.setApplicationEnd(today);

        Policy startsTomorrow = new Policy();
        startsTomorrow.setPolicyId(3L);
        startsTomorrow.setPolicyName("내일 신청 시작");
        startsTomorrow.setApplicationStart(today.plusDays(1));
        startsTomorrow.setApplicationEnd(today.plusDays(10));

        Policy endedYesterday = new Policy();
        endedYesterday.setPolicyId(4L);
        endedYesterday.setPolicyName("어제 신청 마감");
        endedYesterday.setApplicationStart(today.minusDays(10));
        endedYesterday.setApplicationEnd(today.minusDays(1));

        when(policyService.getPolicies(null, null, null, null))
                .thenReturn(List.of(
                        startToday,
                        endToday,
                        startsTomorrow,
                        endedYesterday
                ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertEquals(4, response.policies().size());

        assertEquals("OPEN",
                response.policies().get(0).applicationStatus());
        assertEquals("OPEN",
                response.policies().get(1).applicationStatus());
        assertEquals("UPCOMING",
                response.policies().get(2).applicationStatus());
        assertEquals("CLOSED",
                response.policies().get(3).applicationStatus());

        verify(policyService).getPolicies(null, null, null, null);
    }

    @Test
    void chatPolicyDetailResponseTest() {
        Long userId = 6L;
        String message = "경기도 청년 취업 지원 정책 알려줘";
        LocalDate today = LocalDate.now();

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        "취업", "경기도", null, null
                ));

        Policy policy = new Policy();
        policy.setPolicyId(1L);
        policy.setPolicyName("청년 취업 지원 정책");
        policy.setDescription("경기도 청년 취업 지원");
        policy.setEligibility("경기도 거주 청년");
        policy.setSupportDetails("취업 상담 및 교육 지원");
        policy.setApplicationStart(today.minusDays(5));
        policy.setApplicationEnd(today.plusDays(5));
        policy.setApplicationUrl("https://example.com/apply");
        policy.setSourceUrl("https://example.com/source");
        policy.setLastVerifiedAt(
                LocalDateTime.of(2026, 11, 1, 10, 0)
        );

        when(policyService.getPolicies("취업", "경기도", null, null))
                .thenReturn(List.of(policy));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertEquals(1, response.policies().size());

        var result = response.policies().get(0);

        assertEquals(1L, result.policyId());
        assertEquals("청년 취업 지원 정책", result.policyName());
        assertEquals("경기도 청년 취업 지원", result.description());
        assertEquals("경기도 거주 청년", result.eligibility());
        assertEquals("취업 상담 및 교육 지원", result.supportDetails());
        assertEquals(today.minusDays(5), result.applicationStart());
        assertEquals(today.plusDays(5), result.applicationEnd());
        assertEquals("OPEN", result.applicationStatus());
        assertEquals("https://example.com/apply", result.applicationUrl());
        assertEquals("https://example.com/source", result.sourceUrl());
        assertEquals(LocalDate.of(2026, 11, 1), result.lastVerifiedAt());

        verify(policyService).getPolicies("취업", "경기도", null, null);
        verifyNoInteractions(jobService);
    }

    @Test
    void chatSearchAllConditionsNullTest() {
        Long userId = 6L;
        String message = "채용공고 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(new GeminiSearchConditionResponse(
                        null, null, null, null, null, null, null
                ));

        when(jobService.searchJobs(
                null, null, null, null, null, null, null, userId
        )).thenReturn(List.of());

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("JOB_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertTrue(response.policies().isEmpty());
        assertEquals(
                "검색 조건에 맞는 채용공고를 찾지 못했습니다.",
                response.answer()
        );

        verify(chatConditionService).extractSearchConditions(message, List.of());
        verify(jobService).searchJobs(
                null, null, null, null, null, null, null, userId
        );
        verifyNoInteractions(policyService);
    }

    @Test
    void chatPolicyPartialConditionsNullTest() {
        Long userId = 6L;
        String message = "경기도 청년정책 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        null, "경기도", null, null
                ));

        Policy policy = new Policy();
        policy.setPolicyId(1L);
        policy.setPolicyName("경기도 청년 지원 정책");

        when(policyService.getPolicies(null, "경기도", null, null))
                .thenReturn(List.of(policy));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertTrue(response.recommendations().isEmpty());
        assertEquals(1, response.policies().size());
        assertEquals(
                "경기도 청년 지원 정책",
                response.policies().get(0).policyName()
        );
        assertEquals(
                "검색 조건에 맞는 청년정책 1건을 찾았습니다.",
                response.answer()
        );

        verify(policyService).getPolicies(null, "경기도", null, null);
        verifyNoInteractions(jobService);
    }

    @Test
    void chatInvalidIntentTest() {
        Long userId = 6L;
        String message = "잘못된 질문 유형 테스트";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("INVALID");

        ApiException exception = assertThrows(
                ApiException.class,
                () -> aiChatService.chat(userId, message)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertEquals("INVALID_CHAT_INTENT", exception.getErrorCode());
        assertEquals("지원하지 않는 질문 유형입니다.", exception.getMessage());

        verifyNoInteractions(jobService, policyService);
    }

    @Test
    void chatPolicyRecommendationReasonGyeonggiTest() {
        Long userId = 6L;
        String message = "고양시에서 온라인으로 신청할 수 있는 청년정책 알려줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        null, "고양시", null, "ONLINE"
                ));

        Policy policy = new Policy();
        policy.setPolicyId(1L);
        policy.setPolicyName("경기도 청년 면접 지원");
        policy.setRegion("경기도");
        policy.setApplicationType("ONLINE");

        when(policyService.getPolicies(null, "고양시", null, "ONLINE"))
                .thenReturn(List.of(policy));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertEquals(1, response.policies().size());

        String reason = response.policies().get(0).recommendationReason();

        assertNotNull(reason);
        assertTrue(reason.contains("고양시에 거주하는 청년도"));
        assertTrue(reason.contains("경기도 대상 정책"));
        assertTrue(reason.contains("온라인으로 신청할 수 있는 정책이에요."));

        verify(policyService).getPolicies(null, "고양시", null, "ONLINE");
    }

    @Test
    void chatPolicyRecommendationReasonNationwideTest() {
        Long userId = 6L;
        String message = "고양시 청년이 온라인으로 신청할 수 있는 전국 정책 알려줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("POLICY_SEARCH");

        when(chatConditionService.extractPolicySearchConditions(message, List.of()))
                .thenReturn(new GeminiPolicySearchConditionResponse(
                        null, "고양시", null, "ONLINE"
                ));

        Policy policy = new Policy();
        policy.setPolicyId(2L);
        policy.setPolicyName("전국 청년 취업 지원");
        policy.setRegion("전국");
        policy.setApplicationType("ONLINE");

        when(policyService.getPolicies(null, "고양시", null, "ONLINE"))
                .thenReturn(List.of(policy));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("POLICY_SEARCH", response.intent());
        assertEquals(1, response.policies().size());

        String reason = response.policies().get(0).recommendationReason();

        assertNotNull(reason);
        assertTrue(reason.contains("고양시에 거주하는 청년도"));
        assertTrue(reason.contains("전국 대상 정책"));
        assertTrue(reason.contains("온라인으로 신청할 수 있는 정책이에요."));

        verify(policyService).getPolicies(null, "고양시", null, "ONLINE");
    }

    @Test
    void chatJobRecommendationReasonWithConditionsTest() {
        Long userId = 6L;
        String message =
                "서울 신입 Java 개발자 중 출퇴근 60분 이내 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(new GeminiSearchConditionResponse(
                        "Java", "서울", null, "신입", null, null, 60
                ));

        when(jobService.getCommuteCandidates(
                "Java", "서울", null, "신입", null, null, userId
        )).thenReturn(new CommuteCandidatesResponse(
                37.5,
                127.0,
                List.of(
                        new CommuteCandidateResponse(
                                1L,
                                "Java 백엔드 개발자",
                                "테스트기업",
                                "서울 강남구",
                                "신입",
                                "정규직",
                                "개발",
                                null,
                                37.6,
                                127.1
                        )
                )
        ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("JOB_SEARCH", response.intent());
        assertNotNull(response.commuteData());
        assertEquals(1, response.commuteData().candidates().size());

        var job = response.commuteData().candidates().get(0).job();

        String reason = job.reason();

        assertNotNull(reason);
        assertTrue(reason.contains("서울 강남구에서 근무하는"));
        assertTrue(reason.contains("신입 경력 조건"));
        assertTrue(reason.contains("Java 관련 직무"));

        assertNull(job.commuteTime());
        assertEquals(60, response.commuteData().maxCommuteTime());

        verify(jobService).getCommuteCandidates(
                "Java", "서울", null, "신입", null, null, userId
        );

        verifyNoMoreInteractions(jobService);
        verifyNoInteractions(geminiService, policyService);
    }

    @Test
    void chatJobRecommendationReasonWithoutConditionsTest() {
        Long userId = 6L;
        String message = "채용공고 찾아줘";

        when(chatConditionService.classifyIntent(message, List.of()))
                .thenReturn("JOB_SEARCH");

        when(chatConditionService.extractSearchConditions(message, List.of()))
                .thenReturn(new GeminiSearchConditionResponse(
                        null, null, null, null, null, null, null
                ));

        when(jobService.searchJobs(
                null, null, null, null, null, null, null, userId
        )).thenReturn(List.of(
                new JobSearchResult(
                        1L,
                        "백엔드 개발자",
                        "테스트기업",
                        "서울",
                        "신입",
                        null,
                        "개발"
                )
        ));

        AiChatResponse response = aiChatService.chat(userId, message);

        assertEquals("JOB_SEARCH", response.intent());
        assertEquals(1, response.recommendations().size());

        String reason = response.recommendations().get(0).reason();

        assertNotNull(reason);
        assertTrue(reason.contains("서울에서 근무하는 채용공고예요."));
        assertTrue(reason.contains("자세한 모집 요건도 함께 확인해 보세요."));

        verifyNoInteractions(policyService);
    }
}
