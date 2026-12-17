package com.honjob.service;

import com.honjob.exception.ApiException;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.time.ZoneId;
import java.time.Clock;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.JacksonException;

@Service
public class TransitService {
    private static final Logger log =
            LoggerFactory.getLogger(TransitService.class);
    private final String apiKey;
    @Value("${odsay.server-call-enabled:true}")
    private boolean serverCallEnabled = true;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    private final DailyApiCallLimiter callLimiter;

    private static final ZoneId API_ZONE = ZoneId.of("Asia/Seoul");

    public TransitService(
            @Value("${odsay.api-key}") String apiKey,
            @Value("${odsay.daily-call-limit:30}") int dailyCallLimit
    ) {
        this.apiKey = apiKey;
        this.callLimiter = new DailyApiCallLimiter(
                dailyCallLimit,
                Clock.system(API_ZONE)
        );

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(5000);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();

        this.objectMapper = new ObjectMapper();
    }

    public Integer getTransitTime(
            double startLongitude,
            double startLatitude,
            double endLongitude,
            double endLatitude
    ) {

        if (!serverCallEnabled) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "TRANSIT_SERVER_CALL_DISABLED",
                    "출퇴근 시간은 웹 화면에서 조회해 주세요."
            );
        }

        URI uri = UriComponentsBuilder
                .fromUriString("https://api.odsay.com")
                .path("/v1/api/searchPubTransPathT")
                .queryParam("SX", startLongitude)
                .queryParam("SY", startLatitude)
                .queryParam("EX", endLongitude)
                .queryParam("EY", endLatitude)
                .queryParam("apiKey", apiKey)
                .build()
                .encode()
                .toUri();

        callLimiter.reserveApiCall();

        String response;

        try {
            response = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);

        } catch (RestClientResponseException e) {

            log.warn("ODsay HTTP error: status={}",
                    e.getStatusCode().value());

            if (e.getStatusCode().value() == 429) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "TRANSIT_API_LIMIT_EXCEEDED",
                        "대중교통 이동시간 조회 한도를 초과했습니다. 잠시 후 다시 시도해 주세요."
                );
            }

            throw transitApiError();

        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "TRANSIT_CONNECTION_ERROR",
                    "대중교통 조회 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."
            );
        }

        return parseTransitResponse(response);
    }

    public Integer parseTransitResponse(String response) {

        if (response == null || response.isBlank()) {
            throw invalidTransitResponse();
        }

        try {
            JsonNode root = objectMapper.readTree(response);

            if (root == null || root.isNull()) {
                throw invalidTransitResponse();
            }

            JsonNode error = root.path("error");

            if (!error.isMissingNode()) {

                JsonNode errorDetail = error.isArray()
                        ? error.path(0)
                        : error;

                JsonNode codeNode = errorDetail.path("code");

                if (!codeNode.isString()
                        && !codeNode.isIntegralNumber()) {
                    throw invalidTransitResponse();
                }

                String errorCode = codeNode.isString()
                        ? codeNode.asString()
                        : String.valueOf(codeNode.asInt());

                log.warn("ODsay API error: code={}",
                        errorCode.matches("-?[0-9]{1,10}")
                                ? errorCode : "UNKNOWN");

                return switch (errorCode) {
                    case "-98", "-99", "3", "4", "5", "6" -> null;
                    default -> throw transitApiError();
                };
            }

            JsonNode path = root.path("result").path("path");

            if (!path.isArray()) {
                throw invalidTransitResponse();
            }

            if (path.isEmpty()) {
                return null;
            }

            Integer minTotalTime = null;

            for (JsonNode route : path) {
                JsonNode totalTimeNode =
                        route.path("info").path("totalTime");

                if (!totalTimeNode.isIntegralNumber()) {
                    continue;
                }

                long totalTimeValue = totalTimeNode.asLong();

                if (totalTimeValue <= 0
                        || totalTimeValue > Integer.MAX_VALUE) {
                    continue;
                }

                int totalTime = (int) totalTimeValue;

                if (minTotalTime == null
                        || totalTime < minTotalTime) {
                    minTotalTime = totalTime;
                }
            }

            if (minTotalTime == null) {
                throw invalidTransitResponse();
            }

            return minTotalTime;

        } catch (JacksonException e) {
            throw invalidTransitResponse();
        }
    }

    private ApiException transitApiError() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "TRANSIT_API_ERROR",
                "대중교통 조회 서비스에 문제가 발생했습니다. 잠시 후 다시 시도해 주세요."
        );
    }

    private ApiException invalidTransitResponse() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "TRANSIT_RESPONSE_FORMAT_ERROR",
                "대중교통 조회 응답을 정상적으로 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."
        );
    }
}
