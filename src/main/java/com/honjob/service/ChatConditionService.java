package com.honjob.service;

import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.dto.GeminiPolicySearchConditionResponse;
import com.honjob.dto.AiChatHistoryMessage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ChatConditionService {

    private String normalize(String message) {
        if (message == null) {
            return "";
        }

        return message.trim()
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", "");
    }

    public String classifyIntent(String message) {

        String text = normalize(message);

        if (text.contains("청년정책")
                || text.contains("지원금")
                || text.contains("지원사업")
                || text.contains("청년지원")
                || text.contains("국민취업지원제도")
                || text.contains("청년도약계좌")) {
            return "POLICY_SEARCH";
        }

        if (text.contains("채용")
                || text.contains("공고")
                || text.contains("일자리")
                || text.contains("출퇴근")
                || text.contains("백엔드")
                || text.contains("프론트엔드")
                || text.contains("풀스택")
                || text.contains("개발자")
                || text.contains("신입")
                || text.contains("정규직")
                || text.contains("인턴")
                || text.contains("계약직")) {
            return "JOB_SEARCH";
        }

        return "GENERAL";
    }

    private boolean isFollowUpSearch(String message) {
        String text = normalize(message);

        return text.contains("이내")
                || text.contains("바꿔")
                || text.contains("변경")
                || text.contains("대신")
                || text.contains("조건")
                || text.contains("다시찾아")
                || text.contains("으로찾아")
                || text.contains("로찾아")
                || text.contains("으로추천")
                || text.contains("로추천")
                || text.contains("온라인")
                || text.contains("오프라인")
                || text.contains("인터넷신청")
                || text.contains("방문신청");
    }

    public String classifyIntent(
            String message,
            List<AiChatHistoryMessage> history
    ) {
        String intent = classifyIntent(message);

        if (!"GENERAL".equals(intent)) {
            return intent;
        }

        if (history == null || !isFollowUpSearch(message)) {
            return "GENERAL";
        }

        for (int i = history.size() - 1; i >= 0; i--) {
            AiChatHistoryMessage previous = history.get(i);

            if (!"user".equals(previous.role())) {
                continue;
            }

            String previousIntent = classifyIntent(previous.content());

            if (!"GENERAL".equals(previousIntent)) {
                return previousIntent;
            }
        }

        return "GENERAL";
    }

    private String findFirstMatch(String text, String... candidates) {
        for (String candidate : candidates) {
            if (text.contains(normalize(candidate))) {
                return candidate;
            }
        }

        return null;
    }

    private Integer extractMaxCommuteTime(String text) {
        if (!text.contains("출퇴근")
                && !text.contains("통근")
                && !text.contains("이내")) {
            return null;
        }

        Matcher matcher = Pattern.compile(
                "(?:(\\d{1,2})시간(?:(\\d{1,2})분)?|(\\d{1,3})분)"
        ).matcher(text);

        if (!matcher.find()) {
            return null;
        }

        int minutes;

        if (matcher.group(1) != null) {
            minutes = Integer.parseInt(matcher.group(1)) * 60;

            if (matcher.group(2) != null) {
                minutes += Integer.parseInt(matcher.group(2));
            }
        } else {
            minutes = Integer.parseInt(matcher.group(3));
        }

        return minutes > 0 ? minutes : null;
    }

    public GeminiSearchConditionResponse extractSearchConditions(
            String message
    ) {
        String text = normalize(message);

        String keyword = findFirstMatch(
                text,
                "백엔드", "프론트엔드", "풀스택",
                "웹개발", "서버개발", "개발자",
                "디자인", "마케팅", "기획"
        );

        String location = findFirstMatch(
                text,
                "서울", "경기", "인천"
        );

        String jobCategory = null;

        if (keyword != null) {
            jobCategory = switch (keyword) {
                case "디자인" -> "디자인";
                case "마케팅" -> "마케팅";
                case "기획" -> "기획";
                default -> "개발";
            };
        }

        String careerType = findFirstMatch(
                text,
                "경력무관", "신입", "경력"
        );

        String employmentType = findFirstMatch(
                text,
                "계약직", "정규직", "인턴"
        );

        String certificate = findFirstMatch(
                text,
                "정보처리기사", "네트워크관리사"
        );

        Integer maxCommuteTime = extractMaxCommuteTime(text);

        return new GeminiSearchConditionResponse(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate,
                maxCommuteTime
        );
    }

    private <T> T mergeCondition(T current, T previous) {
        return current != null ? current : previous;
    }

    public GeminiSearchConditionResponse extractSearchConditions(
            String message,
            List<AiChatHistoryMessage> history
    ) {
        GeminiSearchConditionResponse current =
                extractSearchConditions(message);

        if (history == null || !isFollowUpSearch(message)) {
            return current;
        }

        for (int i = history.size() - 1; i >= 0; i--) {
            AiChatHistoryMessage previous = history.get(i);

            if (!"user".equals(previous.role())) {
                continue;
            }

            String intent = classifyIntent(previous.content());

            if ("POLICY_SEARCH".equals(intent)) {
                break;
            }

            if ("GENERAL".equals(intent)
                    && !isFollowUpSearch(previous.content())) {
                break;
            }

            GeminiSearchConditionResponse previousConditions =
                    extractSearchConditions(previous.content());

            current = new GeminiSearchConditionResponse(
                    mergeCondition(current.keyword(), previousConditions.keyword()),
                    mergeCondition(current.location(), previousConditions.location()),
                    mergeCondition(current.jobCategory(), previousConditions.jobCategory()),
                    mergeCondition(current.careerType(), previousConditions.careerType()),
                    mergeCondition(current.employmentType(), previousConditions.employmentType()),
                    mergeCondition(current.certificate(), previousConditions.certificate()),
                    mergeCondition(current.maxCommuteTime(), previousConditions.maxCommuteTime())
            );

            if (!isFollowUpSearch(previous.content())) {
                break;
            }
        }

        return current;
    }

    private Integer extractAge(String text) {
        Matcher matcher = Pattern.compile(
                "(?<!\\d)(\\d{1,2})(?:살|세)"
        ).matcher(text);

        if (!matcher.find()) {
            return null;
        }

        int age = Integer.parseInt(matcher.group(1));

        return age > 0 && age <= 99 ? age : null;
    }

    public GeminiPolicySearchConditionResponse extractPolicySearchConditions(
            String message
    ) {
        String text = normalize(message);

        String keyword = findFirstMatch(
                text,
                "국민취업지원제도",
                "청년도약계좌",
                "청년월세",
                "청년수당",
                "청년기본소득",
                "면접수당",
                "지원금"
        );

        String region = findFirstMatch(
                text,
                "고양시", "파주시", "수원시",
                "성남시", "용인시", "부천시",
                "경기도", "서울", "인천", "전국"
        );

        if (region == null && text.contains("경기")) {
            region = "경기도";
        }

        Integer age = extractAge(text);

        String applicationType = null;

        if (text.contains("온라인") || text.contains("인터넷신청")) {
            applicationType = "ONLINE";
        } else if (text.contains("오프라인") || text.contains("방문신청")) {
            applicationType = "OFFLINE";
        }

        return new GeminiPolicySearchConditionResponse(
                keyword,
                region,
                age,
                applicationType
        );
    }

    public GeminiPolicySearchConditionResponse extractPolicySearchConditions(
            String message,
            List<AiChatHistoryMessage> history
    ) {
        GeminiPolicySearchConditionResponse current =
                extractPolicySearchConditions(message);

        if (history == null || !isFollowUpSearch(message)) {
            return current;
        }

        for (int i = history.size() - 1; i >= 0; i--) {
            AiChatHistoryMessage previous = history.get(i);

            if (!"user".equals(previous.role())) {
                continue;
            }

            String intent = classifyIntent(previous.content());

            if ("JOB_SEARCH".equals(intent)) {
                break;
            }

            if ("GENERAL".equals(intent)
                    && !isFollowUpSearch(previous.content())) {
                break;
            }

            GeminiPolicySearchConditionResponse previousConditions =
                    extractPolicySearchConditions(previous.content());

            current = new GeminiPolicySearchConditionResponse(
                    mergeCondition(current.keyword(), previousConditions.keyword()),
                    mergeCondition(current.region(), previousConditions.region()),
                    mergeCondition(current.age(), previousConditions.age()),
                    mergeCondition(current.applicationType(), previousConditions.applicationType())
            );

            if (!isFollowUpSearch(previous.content())) {
                break;
            }
        }

        return current;
    }
}