package com.honjob.service;

import com.honjob.dto.GeminiSearchConditionResponse;
import com.honjob.exception.ApiException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.core.JacksonException;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class GeminiService {

    private final String apiKey;
    private final RestClient restClient;

    public enum SafeQuestion {
        INTERVIEW,
        RESUME,
        PORTFOLIO,
        JOB_PREPARATION
    }

    public GeminiService(
            @Value("${gemini.api-key}") String apiKey
    ) {
        this.apiKey = apiKey;

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(60));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public String generateSafeAnswer(SafeQuestion question) {

        if (question == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_INPUT",
                    "답변 유형이 올바르지 않습니다."
            );
        }

        String prompt = switch (question) {
            case INTERVIEW -> """
                    신입 취업준비생을 위한 일반적인 면접 준비 방법을
                    한국어로 3~5문장 이내로 안내하세요.
                    """;

            case RESUME -> """
                    신입 취업준비생을 위한 일반적인 이력서 작성 방법을
                    한국어로 3~5문장 이내로 안내하세요.
                    """;

            case PORTFOLIO -> """
                    신입 취업준비생을 위한 일반적인 포트폴리오 작성 방법을
                    한국어로 3~5문장 이내로 안내하세요.
                    """;

            case JOB_PREPARATION -> """
                    신입 취업준비생을 위한 일반적인 취업 준비 방법을
                    한국어로 3~5문장 이내로 안내하세요.
                    """;
        };

        String response = generateContent(prompt);

        return extractResponseText(response);
    }

    private String generateContent(String prompt) {

        if (Boolean.parseBoolean(
                System.getenv("GEMINI_API_DISABLED"))) {

            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_SERVICE_DISABLED",
                    "현재 AI 서비스는 점검 중입니다."
            );
        }

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                )
        );

        try {
            return restClient.post()
                    .uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent")
                    .header("x-goog-api-key", apiKey)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

        } catch (HttpServerErrorException.ServiceUnavailable e) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_SERVICE_UNAVAILABLE",
                    "AI 추천 서비스가 일시적으로 혼잡합니다. 잠시 후 다시 시도해 주세요."
            );

        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_SERVICE_ERROR",
                    "AI 추천 서비스에 연결하지 못했습니다. 잠시 후 다시 시도해 주세요."
            );
        }
    }

    private String extractResponseText(String response) {

        if (response == null || response.isBlank()) {
            throw invalidAiResponse();
        }

        try {
            JsonMapper jsonMapper = new JsonMapper();
            JsonNode root = jsonMapper.readTree(response);

            if (root == null || root.isNull()) {
                throw invalidAiResponse();
            }

            JsonNode textNode = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (!textNode.isString()) {
                throw invalidAiResponse();
            }

            String text = textNode.asString().trim();

            if (text.isBlank()) {
                throw invalidAiResponse();
            }

            return text;

        } catch (JacksonException e) {
            throw invalidAiResponse();
        }
    }

    private ApiException invalidAiResponse() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI_RESPONSE_FORMAT_ERROR",
                "AI 응답을 정상적으로 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."
        );
    }

    public GeminiSearchConditionResponse parseSearchConditions(
            String text
    ) {
        if (text == null || text.isBlank()) {
            throw invalidAiResponse();
        }

        try {
            JsonMapper jsonMapper = new JsonMapper();

            GeminiSearchConditionResponse result = jsonMapper.readValue(
                    text,
                    GeminiSearchConditionResponse.class
            );

            if (result == null) {
                throw invalidAiResponse();
            }

            return result;

        } catch (JacksonException e) {
            throw invalidAiResponse();
        }
    }
}
