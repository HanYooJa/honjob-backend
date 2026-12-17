package com.honjob.service;

import com.honjob.repository.JobRepository;
import com.honjob.repository.CertificateRepository;
import com.honjob.repository.SearchHistoryRepository;
import com.honjob.repository.FavoriteRepository;
import com.honjob.entity.Certificate;
import com.honjob.entity.SearchHistory;
import com.honjob.entity.Favorite;
import com.honjob.entity.Job;
import com.honjob.dto.RecommendationData;
import com.honjob.repository.UserRepository;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.dto.RecommendationContext;
import com.honjob.dto.RecommendationResponse;
import com.honjob.dto.RecommendationJobResponse;
import com.honjob.repository.ResumeRepository;
import com.honjob.entity.Resume;
import com.honjob.dto.Coordinate;
import com.honjob.dto.RecommendationCandidateResponse;
import com.honjob.dto.RecommendationCandidatesResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Service
public class RecommendationService {

    private static final int MAX_COMMUTE_API_CALLS = 5;

    private record ScoredJob(
            RecommendationContext.CandidateJob candidate,
            int score,
            String reason
    ) {
    }

    private final JobRepository jobRepository;
    private final CertificateRepository certificateRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final ResumeRepository resumeRepository;
    private final CommuteTimeService commuteTimeService;

    public RecommendationService(
            JobRepository jobRepository,
            CertificateRepository certificateRepository,
            SearchHistoryRepository searchHistoryRepository,
            FavoriteRepository favoriteRepository,
            UserRepository userRepository,
            ResumeRepository resumeRepository,
            CommuteTimeService commuteTimeService
    ) {
        this.jobRepository = jobRepository;
        this.certificateRepository = certificateRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.resumeRepository = resumeRepository;
        this.commuteTimeService = commuteTimeService;
    }

    public RecommendationData getRecommendationData(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        Resume resume = resumeRepository.findByUser_UserId(userId)
                .orElse(null);

        List<Certificate> certificates =
                certificateRepository.findByUser_UserId(userId);

        List<SearchHistory> searchHistories =
                searchHistoryRepository
                        .findByUser_UserIdOrderBySearchedAtDesc(userId)
                        .stream()
                        .limit(5)
                        .toList();

        List<Favorite> favorites =
                favoriteRepository.findByUser_UserId(userId);

        List<Job> jobs = jobRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(0, 20)
        );

        return new RecommendationData(
                user,
                resume,
                certificates,
                searchHistories,
                favorites,
                jobs
        );
    }

    public RecommendationContext createRecommendationContext(
            RecommendationData data
    ) {
        return createRecommendationContext(data, true);
    }

    private RecommendationContext createRecommendationContextWithoutCommute(
            RecommendationData data
    ) {
        return createRecommendationContext(data, false);
    }

    private RecommendationContext createRecommendationContext(
            RecommendationData data,
            boolean calculateCommute
    ) {

        Resume resume = data.resume();

        String desiredJob = data.user().getDesiredJob();

        if (resume != null
                && resume.getDesiredJob() != null
                && !resume.getDesiredJob().isBlank()) {

            desiredJob = resume.getDesiredJob().trim();
        }

        String resumeCertificates = null;

        if (resume != null
                && resume.getCertificates() != null
                && !resume.getCertificates().isBlank()) {

            resumeCertificates = resume.getCertificates().trim();
        }

        List<String> certificates = data.certificates().stream()
                .filter(certificate -> certificate.getExpiresAt() == null
                        || !certificate.getExpiresAt().isBefore(java.time.LocalDate.now()))
                .map(Certificate::getCertificateName)
                .distinct()
                .toList();

        List<RecommendationContext.SearchCondition> recentSearches =
                data.searchHistories().stream()
                        .map(history -> new RecommendationContext.SearchCondition(
                                history.getKeyword(),
                                history.getLocation(),
                                history.getJobCategory(),
                                history.getCareerType(),
                                history.getEmploymentType(),
                                history.getCertificate(),
                                history.getMaxCommuteTime()
                        ))
                        .toList();

        List<RecommendationContext.FavoriteJob> favorites =
                data.favorites().stream()
                        .map(favorite -> new RecommendationContext.FavoriteJob(
                                favorite.getJob().getTitle(),
                                favorite.getJob().getJobCategory()
                        ))
                        .toList();

        List<RecommendationContext.CandidateJob> candidateJobs =
                createCandidateJobs(data, calculateCommute);

        return new RecommendationContext(
                desiredJob,
                data.user().getLocation(),
                data.user().getMaxCommuteTime(),
                certificates,
                resumeCertificates,
                recentSearches,
                favorites,
                candidateJobs
        );
    }

    private List<RecommendationContext.CandidateJob> createCandidateJobs(
            RecommendationData data,
            boolean calculateCommute
    ) {
        Integer maxCommuteTime = calculateCommute
                ? data.user().getMaxCommuteTime()
                : null;

        Coordinate departureCoordinate = null;

        if (maxCommuteTime != null) {
            try {
                departureCoordinate =
                        commuteTimeService.getDepartureCoordinate(data.user());
            } catch (RestClientException e) {
                throw new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "GEOCODING_API_UNAVAILABLE",
                        "현재 출발지 위치를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요."
                );
            }

            if (departureCoordinate == null) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "LOCATION_REQUIRED",
                        "출퇴근 시간 계산을 위해 출발지 또는 거주 지역을 확인해 주세요."
                );
            }
        }

        List<RecommendationContext.CandidateJob> candidates =
                new ArrayList<>();

        Map<String, Integer> commuteTimeCache = new HashMap<>();

        int apiCallCount = 0;

        for (Job job : data.jobs()) {

            Integer commuteTime = null;

            if (maxCommuteTime != null) {

                if (job.getLatitude() == null
                        || job.getLongitude() == null) {
                    continue;
                }

                String coordinateKey =
                        job.getLatitude() + ":" + job.getLongitude();

                if (commuteTimeCache.containsKey(coordinateKey)) {
                    commuteTime = commuteTimeCache.get(coordinateKey);
                } else {

                    if (apiCallCount >= MAX_COMMUTE_API_CALLS) {
                        continue;
                    }

                    apiCallCount++;

                    try {
                        commuteTime = commuteTimeService.calculateCommuteTime(
                                departureCoordinate,
                                job
                        );
                    } catch (RestClientException e) {
                        throw new ApiException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "TRANSIT_API_UNAVAILABLE",
                                "현재 대중교통 이동시간을 확인할 수 없습니다. 잠시 후 다시 시도해 주세요."
                        );
                    }

                    commuteTimeCache.put(coordinateKey, commuteTime);
                }

                if (commuteTime == null
                        || commuteTime > maxCommuteTime) {
                    continue;
                }
            }

            candidates.add(
                    new RecommendationContext.CandidateJob(
                            job.getJobId(),
                            job.getTitle(),
                            job.getCompanyName(),
                            job.getLocation(),
                            job.getJobCategory(),
                            job.getCareerType(),
                            job.getEmploymentType(),
                            job.getRequiredSkills(),
                            commuteTime
                    )
            );
        }

        return candidates;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }

        return value.trim()
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", "");
    }

    private boolean matches(String target, String keyword) {
        String normalizedTarget = normalize(target);
        String normalizedKeyword = normalize(keyword);

        return !normalizedTarget.isEmpty()
                && !normalizedKeyword.isEmpty()
                && normalizedTarget.contains(normalizedKeyword);
    }

    private ScoredJob scoreCandidate(
            RecommendationContext request,
            RecommendationContext.CandidateJob candidate
    ) {
        int score = 0;
        List<String> reasons = new ArrayList<>();

        String jobText = candidate.title() + " "
                + candidate.jobCategory();

        // 1. 희망 직무
        if (matches(jobText, request.desiredJob())) {
            score += 40;
            reasons.add("희망 직무와 관련된 채용공고입니다.");
        }

        // 2. 등록된 보유 자격증
        boolean certificateMatched = request.certificates().stream()
                .anyMatch(certificate ->
                        matches(candidate.requiredSkills(), certificate));

        if (certificateMatched) {
            score += 20;
            reasons.add("등록한 보유 자격증과 관련된 모집 요건이 있습니다.");
        }

        // 3. 이력서에 작성한 자격증
        if (!certificateMatched
                && request.resumeCertificates() != null) {

            boolean resumeCertificateMatched =
                    java.util.Arrays.stream(
                                    request.resumeCertificates().split("[,;/\\n]"))
                            .anyMatch(certificate ->
                                    matches(candidate.requiredSkills(), certificate));

            if (resumeCertificateMatched) {
                score += 10;
                reasons.add("이력서에 작성한 자격증과 관련된 모집 요건이 있습니다.");
            }
        }

        // 4. 최근 검색 조건
        int bestSearchScore = 0;
        List<String> bestSearchReasons = new ArrayList<>();

        for (var search : request.recentSearches()) {
            int searchScore = 0;
            List<String> searchReasons = new ArrayList<>();

            if (matches(jobText, search.keyword())) {
                searchScore += 15;
                searchReasons.add("최근 검색한 키워드와 관련된 공고입니다.");
            }

            if (matches(candidate.location(), search.location())) {
                searchScore += 10;
                searchReasons.add("최근 검색한 근무 지역과 일치합니다.");
            }

            if (matches(candidate.jobCategory(), search.jobCategory())) {
                searchScore += 10;
                searchReasons.add("최근 검색한 직무 조건과 관련이 있습니다.");
            }

            if (matches(candidate.careerType(), search.careerType())) {
                searchScore += 5;
                searchReasons.add("최근 검색한 경력 조건과 일치합니다.");
            }

            if (matches(candidate.employmentType(), search.employmentType())) {
                searchScore += 5;
                searchReasons.add("최근 검색한 고용 형태와 일치합니다.");
            }

            if (matches(candidate.requiredSkills(), search.certificate())) {
                searchScore += 5;
                searchReasons.add("최근 검색한 자격증과 관련된 모집 요건이 있습니다.");
            }

            if (searchScore > bestSearchScore) {
                bestSearchScore = searchScore;
                bestSearchReasons = searchReasons;
            }
        }

        score += bestSearchScore;
        reasons.addAll(bestSearchReasons);

        // 5. 즐겨찾기 직무
        boolean favoriteMatched = request.favorites().stream()
                .anyMatch(favorite ->
                        matches(candidate.jobCategory(), favorite.jobCategory())
                                || matches(candidate.title(), favorite.title()));

        if (favoriteMatched) {
            score += 10;
            reasons.add("즐겨찾기에 등록한 공고와 관련된 직무입니다.");
        }

        // 6. 거주 지역
        if (matches(candidate.location(), request.location())) {
            score += 5;
            reasons.add("등록한 거주 지역과 관련된 근무 지역입니다.");
        }

        // 7. 출퇴근 시간
        if (candidate.commuteTime() != null) {
            reasons.add("예상 출퇴근 시간은 "
                    + candidate.commuteTime() + "분입니다.");
        }

        return new ScoredJob(
                candidate,
                score,
                String.join(" ", reasons)
        );
    }

    public RecommendationCandidatesResponse getRecommendationCandidates(Long userId) {

        RecommendationData data = getRecommendationData(userId);

        Integer maxCommuteTime = data.user().getMaxCommuteTime();

        Coordinate departureCoordinate = null;

        if (maxCommuteTime != null) {
            try {
                departureCoordinate =
                        commuteTimeService.getDepartureCoordinate(data.user());
            } catch (RestClientException e) {
                throw new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "GEOCODING_API_UNAVAILABLE",
                        "현재 출발지 위치를 확인할 수 없습니다. 잠시 후 다시 시도해 주세요."
                );
            }

            if (departureCoordinate == null) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "LOCATION_REQUIRED",
                        "출퇴근 시간 계산을 위해 출발지 또는 거주 지역을 확인해 주세요."
                );
            }
        }

        RecommendationContext context =
                createRecommendationContextWithoutCommute(data);

        List<RecommendationCandidateResponse> candidates =
                context.candidateJobs().stream()
                        .map(candidate -> scoreCandidate(context, candidate))
                        .filter(scored -> scored.score() > 0)
                        .sorted(
                                java.util.Comparator
                                        .comparingInt(ScoredJob::score)
                                        .reversed()
                        )
                        .map(scored -> {
                            var candidate = scored.candidate();

                            Job job = data.jobs().stream()
                                    .filter(item -> item.getJobId()
                                            .equals(candidate.jobId()))
                                    .findFirst()
                                    .orElseThrow();

                            RecommendationJobResponse response =
                                    new RecommendationJobResponse(
                                            job.getJobId(),
                                            job.getTitle(),
                                            job.getCompanyName(),
                                            job.getLocation(),
                                            job.getCareerType(),
                                            scored.reason(),
                                            job.getEmploymentType(),
                                            job.getDeadline(),
                                            null
                                    );

                            return new RecommendationCandidateResponse(
                                    response,
                                    job.getLatitude() == null
                                            ? null
                                            : job.getLatitude().doubleValue(),
                                    job.getLongitude() == null
                                            ? null
                                            : job.getLongitude().doubleValue()
                            );
                        })
                        .toList();

        return new RecommendationCandidatesResponse(
                maxCommuteTime,
                departureCoordinate == null
                        ? null
                        : departureCoordinate.getLatitude(),
                departureCoordinate == null
                        ? null
                        : departureCoordinate.getLongitude(),
                candidates
        );
    }

    public RecommendationResponse generateRecommendations(Long userId) {
        RecommendationData data = getRecommendationData(userId);

        RecommendationContext request = createRecommendationContext(data);

        if (request.candidateJobs().isEmpty()) {
            return new RecommendationResponse(List.of());
        }

        List<RecommendationJobResponse> recommendations =
                request.candidateJobs().stream()
                        .map(candidate -> scoreCandidate(request, candidate))
                        .filter(scored -> scored.score() > 0)
                        .sorted(
                                java.util.Comparator
                                        .comparingInt(ScoredJob::score)
                                        .reversed()
                        )
                        .limit(5)
                        .map(scored -> {
                            var candidate = scored.candidate();

                            Job job = data.jobs().stream()
                                    .filter(item -> item.getJobId()
                                            .equals(candidate.jobId()))
                                    .findFirst()
                                    .orElseThrow();

                            return new RecommendationJobResponse(
                                    job.getJobId(),
                                    job.getTitle(),
                                    job.getCompanyName(),
                                    job.getLocation(),
                                    job.getCareerType(),
                                    scored.reason(),
                                    job.getEmploymentType(),
                                    job.getDeadline(),
                                    candidate.commuteTime()
                            );
                        })
                        .toList();

        return new RecommendationResponse(recommendations);
    }
}
