package com.honjob.service;

import com.honjob.dto.AiChatResponse;
import com.honjob.dto.AiChatJobResponse;
import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.dto.JobSearchResult;
import com.honjob.dto.AiChatPolicyResponse;
import com.honjob.dto.GeminiPolicySearchConditionResponse;
import com.honjob.entity.Policy;
import com.honjob.exception.ApiException;
import com.honjob.dto.AiChatHistoryMessage;
import com.honjob.dto.AiChatCommuteCandidate;
import com.honjob.dto.AiChatCommuteData;
import com.honjob.dto.CommuteCandidatesResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.LocalDate;

@Service
public class AiChatService {

    private final GeminiService geminiService;
    private final JobService jobService;
    private final PolicyService policyService;
    private final ChatConditionService chatConditionService;

    public AiChatService(
            GeminiService geminiService,
            JobService jobService,
            PolicyService policyService,
            ChatConditionService chatConditionService
    ) {
        this.geminiService = geminiService;
        this.jobService = jobService;
        this.policyService = policyService;
        this.chatConditionService = chatConditionService;
    }

    public AiChatResponse chat(Long userId, String message) {
        return chat(userId, message, List.of());
    }

    public AiChatResponse chat(
            Long userId,
            String message,
            List<AiChatHistoryMessage> history
    ) {

        String intent = chatConditionService.classifyIntent(message, history);

        return switch (intent) {
            case "JOB_SEARCH" -> searchJobs(userId, message, history);
            case "POLICY_SEARCH" -> searchPolicies(message, history);
            case "GENERAL" -> new AiChatResponse(
                    answerGeneralQuestion(message),
                    List.of(),
                    "GENERAL",
                    List.of()
            );
            default -> throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_CHAT_INTENT",
                    "지원하지 않는 질문 유형입니다."
            );
        };
    }

    private String answerGeneralQuestion(String message) {
        String text = message == null
                ? ""
                : message.trim()
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", "");

        if (text.contains("면접")) {
            return geminiService.generateSafeAnswer(
                    GeminiService.SafeQuestion.INTERVIEW
            );
        }

        if (text.contains("이력서")) {
            return geminiService.generateSafeAnswer(
                    GeminiService.SafeQuestion.RESUME
            );
        }

        if (text.contains("포트폴리오")) {
            return geminiService.generateSafeAnswer(
                    GeminiService.SafeQuestion.PORTFOLIO
            );
        }

        if (text.contains("취업준비")) {
            return geminiService.generateSafeAnswer(
                    GeminiService.SafeQuestion.JOB_PREPARATION
            );
        }

        if (text.contains("안녕")) {
            return "안녕하세요! HonJob입니다. "
                    + "채용공고 검색과 청년정책 안내를 도와드릴게요.";
        }

        return "HonJob에서는 채용공고 검색, 청년정책 검색, "
                + "면접 준비, 이력서 및 포트폴리오 작성, "
                + "취업 준비 방법을 안내해 드릴 수 있습니다.";
    }

    private AiChatResponse searchJobs(
            Long userId,
            String message,
            List<AiChatHistoryMessage> history
    ) {
        GeminiSearchConditionResponse conditions =
                chatConditionService.extractSearchConditions(message, history);

        if (conditions.maxCommuteTime() != null) {
            return searchCommuteCandidates(userId, conditions);
        }

        List<JobSearchResult> jobs = jobService.searchJobs(
                conditions.keyword(),
                conditions.location(),
                conditions.jobCategory(),
                conditions.careerType(),
                conditions.employmentType(),
                conditions.certificate(),
                null,
                userId
        );

        List<AiChatJobResponse> recommendations = jobs.stream()
                .map(job -> new AiChatJobResponse(
                        job.jobId(),
                        job.title(),
                        job.companyName(),
                        job.location(),
                        job.careerType(),
                        job.commuteTime(),
                        createJobRecommendationReason(job, conditions)
                ))
                .toList();

        String answer;

        if (recommendations.isEmpty()) {
            answer = "검색 조건에 맞는 채용공고를 찾지 못했습니다.";
        } else {
            answer = "검색 조건에 맞는 채용공고 "
                    + recommendations.size()
                    + "건을 찾았습니다.";
        }

        return new AiChatResponse(
                answer,
                recommendations,
                "JOB_SEARCH",
                List.of()
        );
    }

    private AiChatResponse searchCommuteCandidates(
            Long userId,
            GeminiSearchConditionResponse conditions
    ) {
        CommuteCandidatesResponse response =
                jobService.getCommuteCandidates(
                        conditions.keyword(),
                        conditions.location(),
                        conditions.jobCategory(),
                        conditions.careerType(),
                        conditions.employmentType(),
                        conditions.certificate(),
                        userId
                );

        List<AiChatCommuteCandidate> candidates =
                response.candidates().stream()
                        .map(candidate -> new AiChatCommuteCandidate(
                                new AiChatJobResponse(
                                        candidate.jobId(),
                                        candidate.title(),
                                        candidate.companyName(),
                                        candidate.location(),
                                        candidate.careerType(),
                                        null,
                                        createJobRecommendationReason(
                                                new JobSearchResult(
                                                        candidate.jobId(),
                                                        candidate.title(),
                                                        candidate.companyName(),
                                                        candidate.location(),
                                                        candidate.careerType(),
                                                        null,
                                                        candidate.jobCategory()
                                                ),
                                                conditions
                                        )
                                ),
                                candidate.latitude(),
                                candidate.longitude()
                        ))
                        .toList();

        AiChatCommuteData commuteData =
                new AiChatCommuteData(
                        conditions.maxCommuteTime(),
                        response.startLatitude(),
                        response.startLongitude(),
                        candidates
                );

        return new AiChatResponse(
                "출퇴근 시간을 계산하고 있습니다.",
                List.of(),
                "JOB_SEARCH",
                List.of(),
                commuteData
        );
    }

    private AiChatResponse searchPolicies(
            String message,
            List<AiChatHistoryMessage> history
    ) {
        GeminiPolicySearchConditionResponse conditions =
                chatConditionService.extractPolicySearchConditions(message, history);

        List<Policy> policies = policyService.getPolicies(
                conditions.keyword(),
                conditions.region(),
                conditions.age(),
                conditions.applicationType()
        );

        List<AiChatPolicyResponse> policyResponses = policies.stream()
                .map(policy -> new AiChatPolicyResponse(
                        policy.getPolicyId(),
                        policy.getPolicyName(),
                        policy.getDescription(),
                        policy.getEligibility(),
                        policy.getSupportDetails(),
                        policy.getApplicationStart(),
                        policy.getApplicationEnd(),
                        calculateApplicationStatus(
                                policy.getApplicationStart(),
                                policy.getApplicationEnd()
                        ),
                        policy.getApplicationType(),
                        policy.getApplicationUrl(),
                        policy.getSourceUrl(),
                        policy.getLastVerifiedAt() == null
                                ? null
                                : policy.getLastVerifiedAt().toLocalDate(),
                        createPolicyRecommendationReason(policy, conditions)
                ))
                .toList();

        String answer;

        if (policyResponses.isEmpty()) {
            answer = "검색 조건에 맞는 청년정책을 찾지 못했습니다.";
        } else {
            answer = "검색 조건에 맞는 청년정책 "
                    + policyResponses.size()
                    + "건을 찾았습니다.";
        }

        return new AiChatResponse(
                answer,
                List.of(),
                "POLICY_SEARCH",
                policyResponses
        );
    }

    private String createJobRecommendationReason(
            JobSearchResult job,
            GeminiSearchConditionResponse conditions
    ) {
        List<String> reasons = new java.util.ArrayList<>();

        String keyword = conditions.keyword();
        String location = job.location();
        String careerType = job.careerType();

        if (location != null && !location.isBlank()) {
            reasons.add(location + "에서 근무하는 채용공고예요.");
        }

        if (careerType != null
                && conditions.careerType() != null
                && careerType.equals(conditions.careerType())) {
            reasons.add(careerType + " 경력 조건에 맞는 공고입니다.");
        }

        if (keyword != null && !keyword.isBlank()) {
            reasons.add(
                    keyword + " 관련 직무를 찾고 계신다면 "
                            + "살펴볼 만한 공고예요."
            );
        }

        if (conditions.certificate() != null
                && !conditions.certificate().isBlank()) {
            reasons.add(
                    conditions.certificate()
                            + " 자격증이 채용공고의 모집 요건에 포함되어 있어 추천해요."
            );
        }

        if (conditions.maxCommuteTime() != null
                && job.commuteTime() != null
                && job.commuteTime() <= conditions.maxCommuteTime()) {
            reasons.add(
                    "예상 출퇴근 시간은 "
                            + job.commuteTime()
                            + "분으로, 희망하신 "
                            + conditions.maxCommuteTime()
                            + "분 이내 조건을 충족해요."
            );
        }

        if (reasons.isEmpty()) {
            return "관심 있는 채용공고인지 살펴보세요. "
                    + "자세한 모집 요건은 상세 페이지에서 확인할 수 있어요.";
        }

        return String.join(" ", reasons)
                + " 자세한 모집 요건도 함께 확인해 보세요.";
    }

    private String createPolicyRecommendationReason(
            Policy policy,
            GeminiPolicySearchConditionResponse conditions
    ) {
        List<String> reasons = new java.util.ArrayList<>();

        String requestedRegion = conditions.region();
        String policyRegion = policy.getRegion();

        if (requestedRegion != null && policyRegion != null) {
            if (policyRegion.equals("전국")) {
                reasons.add(
                        requestedRegion
                                + "에 거주하는 청년도 대상에 포함될 수 있는 "
                                + "전국 대상 정책이에요."
                );
            } else if (policyRegion.equals(requestedRegion)) {
                reasons.add(
                        requestedRegion
                                + " 지역을 대상으로 하는 청년정책이에요."
                );
            } else if ((policyRegion.equals("경기도")
                    || policyRegion.equals("경기"))
                    && List.of(
                    "수원시", "용인시", "고양시", "화성시",
                    "성남시", "부천시", "남양주시", "안산시",
                    "평택시", "안양시", "시흥시", "파주시",
                    "김포시", "의정부시", "광주시", "하남시",
                    "광명시", "군포시", "양주시", "오산시",
                    "이천시", "안성시", "구리시", "의왕시",
                    "포천시", "양평군", "여주시", "동두천시",
                    "과천시", "가평군", "연천군"
            ).contains(requestedRegion)) {
                reasons.add(
                        requestedRegion
                                + "에 거주하는 청년도 대상에 포함될 수 있는 "
                                + "경기도 대상 정책이에요."
                );
            }
        }

        if ("ONLINE".equals(conditions.applicationType())
                && "ONLINE".equals(policy.getApplicationType())) {
            reasons.add("온라인으로 신청할 수 있는 정책이에요.");
        }

        if (conditions.age() != null) {
            reasons.add(
                    conditions.age()
                            + "세를 기준으로 검색한 결과에 포함된 정책이에요."
            );
        }

        if (reasons.isEmpty()) {
            return "관심 있는 청년 지원 정책인지 살펴보세요. "
                    + "지원 대상과 신청 조건은 상세 페이지에서 확인해 주세요.";
        }

        return String.join(" ", reasons)
                + " 실제 신청 가능 여부는 상세 지원 자격을 확인해 주세요.";
    }

    private String calculateApplicationStatus(
            LocalDate applicationStart,
            LocalDate applicationEnd
    ) {
        LocalDate today = LocalDate.now();

        if (applicationStart == null || applicationEnd == null) {
            return "UNKNOWN";
        }

        if (today.isBefore(applicationStart)) {
            return "UPCOMING";
        }

        if (today.isAfter(applicationEnd)) {
            return "CLOSED";
        }

        return "OPEN";
    }
}
