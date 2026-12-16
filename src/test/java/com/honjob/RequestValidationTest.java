package com.honjob;

import com.honjob.dto.CertificateRequest;
import com.honjob.dto.FavoriteRequest;
import com.honjob.dto.SearchHistoryRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class RequestValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    private CertificateRequest createValidCertificateRequest() {
        CertificateRequest request = new CertificateRequest();

        ReflectionTestUtils.setField(
                request, "name", "정보처리기사");

        ReflectionTestUtils.setField(
                request, "issuedBy", "한국산업인력공단");

        ReflectionTestUtils.setField(
                request, "issuedAt", LocalDate.now().minusDays(1));

        return request;
    }

    private boolean hasViolation(Object request, String field) {
        return validator.validate(request)
                .stream()
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals(field));
    }

    // 자격증 요청 검증

    @Test
    void validCertificateRequestPassesValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void blankCertificateNameFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(request, "name", " ");

        assertTrue(hasViolation(request, "name"));
    }

    @Test
    void longCertificateNameFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request, "name", "가".repeat(101));

        assertTrue(hasViolation(request, "name"));
    }

    @Test
    void blankIssuerFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(request, "issuedBy", " ");

        assertTrue(hasViolation(request, "issuedBy"));
    }

    @Test
    void longIssuerFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request, "issuedBy", "가".repeat(101));

        assertTrue(hasViolation(request, "issuedBy"));
    }

    @Test
    void missingIssuedDateFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request, "issuedAt", null);

        assertTrue(hasViolation(request, "issuedAt"));
    }

    @Test
    void futureIssuedDateFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request, "issuedAt", LocalDate.now().plusDays(1));

        assertTrue(hasViolation(request, "issuedAt"));
    }

    @Test
    void expirationBeforeIssuedDateFailsValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request,
                "expiresAt",
                request.getIssuedAt().minusDays(1)
        );

        assertTrue(
                hasViolation(request, "validExpirationDate")
        );
    }

    @Test
    void validExpirationDatePassesValidation() {
        CertificateRequest request =
                createValidCertificateRequest();

        ReflectionTestUtils.setField(
                request,
                "expiresAt",
                request.getIssuedAt().plusYears(1)
        );

        assertTrue(validator.validate(request).isEmpty());
    }

    // 즐겨찾기 요청 검증

    @Test
    void validFavoriteRequestPassesValidation() {
        FavoriteRequest request = new FavoriteRequest();
        request.setJobId(1L);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void missingJobIdFailsValidation() {
        FavoriteRequest request = new FavoriteRequest();

        assertTrue(hasViolation(request, "jobId"));
    }

    @Test
    void zeroJobIdFailsValidation() {
        FavoriteRequest request = new FavoriteRequest();
        request.setJobId(0L);

        assertTrue(hasViolation(request, "jobId"));
    }

    @Test
    void negativeJobIdFailsValidation() {
        FavoriteRequest request = new FavoriteRequest();
        request.setJobId(-1L);

        assertTrue(hasViolation(request, "jobId"));
    }

    // 검색 기록 요청 검증

    @Test
    void validSearchHistoryRequestPassesValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        ReflectionTestUtils.setField(
                request, "keyword", "백엔드");

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void longKeywordFailsValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        ReflectionTestUtils.setField(
                request, "keyword", "가".repeat(256));

        assertTrue(hasViolation(request, "keyword"));
    }

    @Test
    void longNestedFilterFieldsFailValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        SearchHistoryRequest.Filters filters =
                new SearchHistoryRequest.Filters();

        ReflectionTestUtils.setField(
                filters, "location", "가".repeat(101));

        ReflectionTestUtils.setField(
                filters, "jobCategory", "가".repeat(101));

        ReflectionTestUtils.setField(
                filters, "careerType", "가".repeat(21));

        ReflectionTestUtils.setField(
                filters, "employmentType", "가".repeat(31));

        ReflectionTestUtils.setField(
                filters, "certificate", "가".repeat(101));

        ReflectionTestUtils.setField(
                request, "filters", filters);

        assertAll(
                () -> assertTrue(
                        hasViolation(request, "filters.location")),

                () -> assertTrue(
                        hasViolation(request, "filters.jobCategory")),

                () -> assertTrue(
                        hasViolation(request, "filters.careerType")),

                () -> assertTrue(
                        hasViolation(request, "filters.employmentType")),

                () -> assertTrue(
                        hasViolation(request, "filters.certificate"))
        );
    }

    @Test
    void zeroCommuteTimeFailsValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        SearchHistoryRequest.Filters filters =
                new SearchHistoryRequest.Filters();

        ReflectionTestUtils.setField(
                filters, "maxCommuteTime", 0);

        ReflectionTestUtils.setField(
                request, "filters", filters);

        assertTrue(
                hasViolation(request, "filters.maxCommuteTime")
        );
    }

    @Test
    void negativeCommuteTimeFailsValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        SearchHistoryRequest.Filters filters =
                new SearchHistoryRequest.Filters();

        ReflectionTestUtils.setField(
                filters, "maxCommuteTime", -1);

        ReflectionTestUtils.setField(
                request, "filters", filters);

        assertTrue(
                hasViolation(request, "filters.maxCommuteTime")
        );
    }

    @Test
    void validNestedFiltersPassValidation() {
        SearchHistoryRequest request =
                new SearchHistoryRequest();

        SearchHistoryRequest.Filters filters =
                new SearchHistoryRequest.Filters();

        ReflectionTestUtils.setField(
                filters, "location", "서울");

        ReflectionTestUtils.setField(
                filters, "maxCommuteTime", 60);

        ReflectionTestUtils.setField(
                request, "filters", filters);

        assertTrue(validator.validate(request).isEmpty());
    }
}