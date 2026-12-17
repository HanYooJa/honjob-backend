package com.honjob.service;

import com.honjob.repository.JobRepository;
import com.honjob.dto.JobResponse;
import com.honjob.dto.JobListResponse;
import com.honjob.entity.Job;
import com.honjob.exception.ApiException;
import com.honjob.repository.UserRepository;
import com.honjob.entity.User;
import com.honjob.dto.Coordinate;
import com.honjob.dto.JobSearchResult;
import com.honjob.dto.JobPageResponse;
import com.honjob.dto.CommuteCandidateResponse;
import com.honjob.dto.CommuteCandidatesResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Objects;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final GeocodingService geocodingService;
    private final TransitService transitService;

    public JobService(
            JobRepository jobRepository,
            UserRepository userRepository,
            GeocodingService geocodingService,
            TransitService transitService
    ) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.geocodingService = geocodingService;
        this.transitService = transitService;
    }

    public List<JobListResponse> getJobs(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate,
            Integer maxCommuteTime,
            Long userId
    ) {
        return searchJobs(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate,
                maxCommuteTime,
                userId
        ).stream()
                .map(job -> new JobListResponse(
                        job.jobId(),
                        job.title(),
                        job.companyName(),
                        job.location(),
                        job.careerType(),
                        job.jobCategory(),
                        job.commuteTime(),
                        job.deadline()
                ))
                .toList();
    }

    public JobPageResponse getJobsPage(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate,
            Integer maxCommuteTime,
            Long userId,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "페이지 번호 또는 페이지 크기가 올바르지 않습니다."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "jobId")
        );

        if (maxCommuteTime != null) {
            List<JobListResponse> jobs = getJobs(
                    keyword,
                    location,
                    jobCategory,
                    careerType,
                    employmentType,
                    certificate,
                    maxCommuteTime,
                    userId
            ).stream()
                    .sorted((a, b) -> Long.compare(b.getJobId(), a.getJobId()))
                    .toList();

            int totalElements = jobs.size();
            int totalPages = (int) Math.ceil((double) totalElements / size);

            int start = (int) Math.min(pageable.getOffset(), totalElements);
            int end = (int) Math.min((long) start + size, totalElements);

            return new JobPageResponse(
                    jobs.subList(start, end),
                    page,
                    size,
                    totalElements,
                    totalPages,
                    page == 0,
                    page >= totalPages - 1
            );
        }

        Specification<Job> spec = buildJobSpecification(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate
        );

        Page<Job> jobPage;

        if (spec == null) {
            jobPage = jobRepository.findAll(pageable);
        } else {
            jobPage = jobRepository.findAll(spec, pageable);
        }

        List<JobListResponse> content = jobPage.getContent()
                .stream()
                .map(job -> new JobListResponse(
                        job.getJobId(),
                        job.getTitle(),
                        job.getCompanyName(),
                        job.getLocation(),
                        job.getCareerType(),
                        job.getJobCategory(),
                        null,
                        job.getDeadline()
                ))
                .toList();

        return new JobPageResponse(
                content,
                jobPage.getNumber(),
                jobPage.getSize(),
                jobPage.getTotalElements(),
                jobPage.getTotalPages(),
                jobPage.isFirst(),
                jobPage.isLast()
        );
    }

    public List<JobSearchResult> searchJobs(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            Integer maxCommuteTime,
            Long userId
    ) {
        return searchJobs(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                null,
                maxCommuteTime,
                userId
        );
    }

    public List<JobSearchResult> searchJobs(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate,
            Integer maxCommuteTime,
            Long userId
    ) {
        if (maxCommuteTime != null && maxCommuteTime <= 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PARAMETER",
                    "최대 출퇴근 시간은 1분 이상이어야 합니다."
            );
        }

        if (maxCommuteTime != null && userId == null) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "로그인이 필요합니다."
            );
        }

        Coordinate userCoordinate = null;

        if (maxCommuteTime != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.NOT_FOUND,
                            "USER_NOT_FOUND",
                            "사용자를 찾을 수 없습니다."
                    ));

            String departureAddress = user.getDepartureAddress();

            if (departureAddress == null || departureAddress.isBlank()) {
                departureAddress = user.getLocation();
            }

            if (departureAddress == null || departureAddress.isBlank()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "LOCATION_REQUIRED",
                        "출퇴근 시간 계산을 위해 마이페이지에서 출발지 또는 거주 지역을 등록해 주세요."
                );
            }

            userCoordinate = geocodingService.getCoordinate(departureAddress);

            if (userCoordinate == null) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "LOCATION_REQUIRED",
                        "출발지의 위치를 확인할 수 없습니다. 등록된 주소를 확인해 주세요."
                );
            }
        }

        Specification<Job> spec = buildJobSpecification(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate
        );

        List<Job> jobs;

        if (spec == null) {
            jobs = jobRepository.findAll();
        } else {
            jobs = jobRepository.findAll(spec);
        }

        List<JobSearchResult> results;

        if (maxCommuteTime != null) {
            Coordinate coordinate = userCoordinate;

            results = jobs.stream()
                    .map(job -> {
                        if (job.getLatitude() == null || job.getLongitude() == null) {
                            return null;
                        }

                        Integer transitTime = transitService.getTransitTime(
                                coordinate.getLongitude(),
                                coordinate.getLatitude(),
                                job.getLongitude().doubleValue(),
                                job.getLatitude().doubleValue()
                        );

                        if (transitTime == null
                                || transitTime <= 0
                                || transitTime > maxCommuteTime) {
                            return null;
                        }

                        return new JobSearchResult(
                                job.getJobId(),
                                job.getTitle(),
                                job.getCompanyName(),
                                job.getLocation(),
                                job.getCareerType(),
                                transitTime,
                                job.getJobCategory(),
                                job.getDeadline()
                        );
                    })
                    .filter(Objects::nonNull)
                    .toList();
        } else {
            results = jobs.stream()
                    .map(job -> new JobSearchResult(
                            job.getJobId(),
                            job.getTitle(),
                            job.getCompanyName(),
                            job.getLocation(),
                            job.getCareerType(),
                            null,
                            job.getJobCategory(),
                            job.getDeadline()
                    ))
                    .toList();
        }

        return results;
    }

    public CommuteCandidatesResponse getCommuteCandidates(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate,
            Long userId
    ) {
        if (userId == null) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "UNAUTHORIZED",
                    "로그인이 필요합니다."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        String departureAddress = user.getDepartureAddress();

        if (departureAddress == null || departureAddress.isBlank()) {
            departureAddress = user.getLocation();
        }

        if (departureAddress == null || departureAddress.isBlank()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "LOCATION_REQUIRED",
                    "마이페이지에서 출발지 또는 거주 지역을 등록해 주세요."
            );
        }

        Coordinate coordinate =
                geocodingService.getCoordinate(departureAddress);

        if (coordinate == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "LOCATION_REQUIRED",
                    "출발지의 위치를 확인할 수 없습니다."
            );
        }

        Specification<Job> spec = buildJobSpecification(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate
        );

        Sort sort = Sort.by(Sort.Direction.DESC, "jobId");

        List<Job> jobs = spec == null
                ? jobRepository.findAll(sort)
                : jobRepository.findAll(spec, sort);

        List<CommuteCandidateResponse> candidates = jobs.stream()
                .filter(job -> job.getLatitude() != null
                        && job.getLongitude() != null)
                .map(job -> new CommuteCandidateResponse(
                        job.getJobId(),
                        job.getTitle(),
                        job.getCompanyName(),
                        job.getLocation(),
                        job.getCareerType(),
                        job.getEmploymentType(),
                        job.getJobCategory(),
                        job.getDeadline() == null
                                ? null
                                : job.getDeadline().toString(),
                        job.getLatitude().doubleValue(),
                        job.getLongitude().doubleValue()
                ))
                .toList();

        return new CommuteCandidatesResponse(
                coordinate.getLatitude(),
                coordinate.getLongitude(),
                candidates
        );
    }

    private Specification<Job> buildJobSpecification(
            String keyword,
            String location,
            String jobCategory,
            String careerType,
            String employmentType,
            String certificate
    ) {
        Specification<Job> spec = null;

        if (location != null && !location.isBlank()) {
            spec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.like(
                            root.get("location"),
                            "%" + location + "%"
                    );
        }

        if (careerType != null && !careerType.isBlank()) {
            Specification<Job> careerSpec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(
                            root.get("careerType"),
                            careerType
                    );

            spec = spec == null ? careerSpec : spec.and(careerSpec);
        }

        if (jobCategory != null && !jobCategory.isBlank()) {
            Specification<Job> categorySpec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(
                            root.get("jobCategory"),
                            jobCategory
                    );

            spec = spec == null ? categorySpec : spec.and(categorySpec);
        }

        if (employmentType != null && !employmentType.isBlank()) {
            Specification<Job> employmentSpec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(
                            root.get("employmentType"),
                            employmentType
                    );

            spec = spec == null ? employmentSpec : spec.and(employmentSpec);
        }

        if (keyword != null && !keyword.isBlank()) {
            Specification<Job> keywordSpec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.or(
                            criteriaBuilder.like(
                                    root.get("title"),
                                    "%" + keyword + "%"
                            ),
                            criteriaBuilder.like(
                                    root.get("companyName"),
                                    "%" + keyword + "%"
                            ),
                            criteriaBuilder.like(
                                    root.get("requiredSkills"),
                                    "%" + keyword + "%"
                            )
                    );

            spec = spec == null ? keywordSpec : spec.and(keywordSpec);
        }

        if (certificate != null && !certificate.isBlank()) {
            Specification<Job> certificateSpec = (root, query, criteriaBuilder) ->
                    criteriaBuilder.like(
                            root.get("requiredSkills"),
                            "%" + certificate.trim() + "%"
                    );

            spec = spec == null ? certificateSpec : spec.and(certificateSpec);
        }

        return spec;
    }

    public JobResponse getJob(Long jobId) {
        return jobRepository.findById(jobId)
                .map(job -> new JobResponse(
                        job.getJobId(),
                        job.getCompanyName(),
                        job.getTitle(),
                        job.getJobCategory(),
                        job.getCareerType(),
                        job.getEmploymentType(),
                        job.getLocation(),
                        job.getLatitude(),
                        job.getLongitude(),
                        job.getSalary(),
                        job.getDescription(),
                        job.getRequiredSkills(),
                        job.getSourceUrl(),
                        job.getDeadline()
                ))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "JOB_NOT_FOUND",
                        "채용공고를 찾을 수 없습니다."
                ));
    }
}
