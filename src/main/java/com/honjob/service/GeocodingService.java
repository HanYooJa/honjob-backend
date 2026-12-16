package com.honjob.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;

import com.honjob.dto.Coordinate;
import com.honjob.exception.ApiException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.JacksonException;

@Service
public class GeocodingService {

    private final String clientId;
    private final String clientSecret;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeocodingService(
            @Value("${naver.maps.client-id}") String clientId,
            @Value("${naver.maps.client-secret}") String clientSecret
    ) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(5000);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    public Coordinate getCoordinate(String address) {

        if (address == null || address.isBlank()) {
            return null;
        }

        URI uri = UriComponentsBuilder
                .fromUriString("https://maps.apigw.ntruss.com")
                .path("/map-geocode/v2/geocode")
                .queryParam("query", address)
                .build()
                .encode()
                .toUri();

        String response;

        try {
            response = restClient.get()
                    .uri(uri)
                    .header("x-ncp-apigw-api-key-id", clientId)
                    .header("x-ncp-apigw-api-key", clientSecret)
                    .retrieve()
                    .body(String.class);

        } catch (RestClientResponseException e) {

            if (e.getStatusCode().value() == 429) {
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "GEOCODING_API_LIMIT_EXCEEDED",
                        "위치 조회 요청 한도를 초과했습니다. 잠시 후 다시 시도해 주세요."
                );
            }

            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GEOCODING_API_ERROR",
                    "위치 조회 서비스에 문제가 발생했습니다. 잠시 후 다시 시도해 주세요."
            );

        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "GEOCODING_CONNECTION_ERROR",
                    "위치 조회 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."
            );
        }

        return parseCoordinateResponse(response);
    }

    public Coordinate parseCoordinateResponse(String response) {

        if (response == null || response.isBlank()) {
            throw invalidGeocodingResponse();
        }

        try {
            JsonNode root = objectMapper.readTree(response);

            if (root == null || root.isNull()) {
                throw invalidGeocodingResponse();
            }

            JsonNode addresses = root.path("addresses");

            if (!addresses.isArray()) {
                throw invalidGeocodingResponse();
            }

            if (addresses.isEmpty()) {
                return null;
            }

            JsonNode firstAddress = addresses.path(0);

            JsonNode x = firstAddress.path("x");
            JsonNode y = firstAddress.path("y");

            if ((!x.isString() && !x.isNumber())
                    || (!y.isString() && !y.isNumber())) {
                throw invalidGeocodingResponse();
            }

            double longitude = x.isNumber()
                    ? x.asDouble()
                    : Double.parseDouble(x.asString());

            double latitude = y.isNumber()
                    ? y.asDouble()
                    : Double.parseDouble(y.asString());

            if (!Double.isFinite(longitude)
                    || !Double.isFinite(latitude)
                    || longitude < -180
                    || longitude > 180
                    || latitude < -90
                    || latitude > 90) {
                throw invalidGeocodingResponse();
            }

            return new Coordinate(latitude, longitude);

        } catch (JacksonException | NumberFormatException e) {
            throw invalidGeocodingResponse();
        }
    }

    private ApiException invalidGeocodingResponse() {
        return new ApiException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "GEOCODING_RESPONSE_FORMAT_ERROR",
                "위치 조회 응답을 정상적으로 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."
        );
    }
}
