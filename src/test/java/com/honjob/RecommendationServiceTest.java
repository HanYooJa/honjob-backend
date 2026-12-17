package com.honjob;

import com.honjob.dto.RecommendationJobResponse;
import com.honjob.dto.RecommendationResponse;
import com.honjob.entity.Job;
import com.honjob.entity.User;
import com.honjob.repository.*;
import com.honjob.service.GeminiService;
import com.honjob.service.RecommendationService;
import com.honjob.dto.RecommendationData;
import com.honjob.dto.RecommendationContext;
import com.honjob.entity.Resume;
import com.honjob.entity.Certificate;
import com.honjob.entity.SearchHistory;
import com.honjob.entity.Favorite;
import com.honjob.service.CommuteTimeService;
import com.honjob.dto.Coordinate;
import com.honjob.exception.ApiException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import java.time.LocalDate;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private SearchHistoryRepository searchHistoryRepository;

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private GeminiService geminiService;

    @Mock
    private CommuteTimeService commuteTimeService;

    @InjectMocks
    private RecommendationService recommendationService;

    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        User user = new User();

        user.setUserId(userId);
        user.setDesiredJob("프론트엔드");
        user.setLocation("서울");
        user.setMaxCommuteTime(60);

        lenient().when(commuteTimeService.getDepartureCoordinate(any(User.class)))
                .thenReturn(new Coordinate(37.5665, 126.9780));

        lenient().when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenReturn(40);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        when(certificateRepository.findByUser_UserId(userId))
                .thenReturn(List.of());

        when(searchHistoryRepository
                .findByUser_UserIdOrderBySearchedAtDesc(userId))
                .thenReturn(List.of());

        when(favoriteRepository.findByUser_UserId(userId))
                .thenReturn(List.of());

        List<Job> jobs = LongStream.rangeClosed(1, 7)
                .mapToObj(this::createJob)
                .toList();

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);
    }

    private Job createJob(long id) {
        Job job = mock(Job.class);

        lenient().when(job.getJobId()).thenReturn(id);

        lenient().when(job.getLatitude())
                .thenReturn(new BigDecimal("37.4979420"));

        lenient().when(job.getLongitude())
                .thenReturn(new BigDecimal("127.0276210"));

        return job;
    }

    private Job createMatchingJob(
            long id, String title, String location
    ) {
        Job job = createJob(id);

        when(job.getTitle()).thenReturn(title);
        when(job.getLocation()).thenReturn(location);

        return job;
    }

    @Test
    void unrelatedRecommendationsAreFiltered() {
        List<Job> jobs = List.of(
                createMatchingJob(1L, "프론트엔드 개발자", "서울"),
                createMatchingJob(2L, "회계 담당자", "부산"),
                createMatchingJob(3L, "영업 담당자", "대구"),
                createMatchingJob(4L, "프론트엔드 개발자", "경기")
        );

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        List<RecommendationJobResponse> result =
                response.getRecommendations();

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getJobId());
        assertEquals(4L, result.get(1).getJobId());

        assertTrue(result.get(0).getReason().contains("희망 직무"));

        verifyNoInteractions(geminiService);
    }

    @Test
    void recommendationsAreLimitedToFive() {
        List<Job> jobs = LongStream.rangeClosed(1, 7)
                .mapToObj(id -> createMatchingJob(
                        id, "프론트엔드 개발자", "서울"))
                .toList();

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        assertEquals(5, response.getRecommendations().size());

        verifyNoInteractions(geminiService);
    }

    @Test
    void noMatchingJobsReturnsEmptyList() {
        List<Job> jobs = List.of(
                createMatchingJob(1L, "회계 담당자", "부산"),
                createMatchingJob(2L, "영업 담당자", "대구")
        );

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        assertTrue(response.getRecommendations().isEmpty());

        verifyNoInteractions(geminiService);
    }

    @Test
    void recommendationsAreSortedByScore() {
        List<Job> jobs = List.of(
                createMatchingJob(1L, "회계 담당자", "서울"),
                createMatchingJob(2L, "프론트엔드 개발자", "경기"),
                createMatchingJob(3L, "프론트엔드 개발자", "서울")
        );

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        List<Long> jobIds = response.getRecommendations()
                .stream()
                .map(RecommendationJobResponse::getJobId)
                .toList();

        assertEquals(List.of(3L, 2L, 1L), jobIds);

        verifyNoInteractions(geminiService);
    }

    @Test
    void resumeDesiredJobHasPriority() {

        Resume resume = new Resume();
        resume.setDesiredJob("  백엔드  ");

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals("백엔드", request.desiredJob());
    }

    @Test
    void blankResumeDesiredJobUsesUserDesiredJob() {

        Resume resume = new Resume();
        resume.setDesiredJob("   ");

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals("프론트엔드", request.desiredJob());
    }

    @Test
    void missingResumeUsesUserInformation() {

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertNull(data.resume());
        assertEquals("프론트엔드", request.desiredJob());
        assertNull(request.resumeCertificates());
    }

    @Test
    void resumeCertificatesAreIncluded() {

        Resume resume = new Resume();
        resume.setCertificates("  정보처리기사, SQLD  ");

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(
                "정보처리기사, SQLD",
                request.resumeCertificates()
        );
    }

    @Test
    void expiredCertificatesAreExcluded() {

        Certificate expired = new Certificate();
        expired.setCertificateName("만료된 자격증");
        expired.setExpiresAt(LocalDate.now().minusDays(1));

        Certificate valid = new Certificate();
        valid.setCertificateName("SQLD");
        valid.setExpiresAt(LocalDate.now().plusDays(30));

        Certificate permanent = new Certificate();
        permanent.setCertificateName("정보처리기사");

        Certificate expiresToday = new Certificate();
        expiresToday.setCertificateName("오늘 만료되는 자격증");
        expiresToday.setExpiresAt(LocalDate.now());

        when(certificateRepository.findByUser_UserId(userId))
                .thenReturn(List.of(
                        expired,
                        valid,
                        permanent,
                        expiresToday
                ));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(
                List.of(
                        "SQLD",
                        "정보처리기사",
                        "오늘 만료되는 자격증"
                ),
                request.certificates()
        );

        assertFalse(
                request.certificates().contains("만료된 자격증")
        );
    }

    @Test
    void userLocationAndMaxCommuteTimeAreIncluded() {

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals("서울", request.location());
        assertEquals(60, request.maxCommuteTime());
    }

    @Test
    void registeredAndResumeCertificatesRemainSeparate() {

        Resume resume = new Resume();
        resume.setCertificates("정보처리기사, SQLD");

        Certificate certificate = new Certificate();
        certificate.setCertificateName("정보처리기사");

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        when(certificateRepository.findByUser_UserId(userId))
                .thenReturn(List.of(certificate));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(
                List.of("정보처리기사"),
                request.certificates()
        );

        assertEquals(
                "정보처리기사, SQLD",
                request.resumeCertificates()
        );
    }

    @Test
    void recentSearchConditionsAreIncluded() {

        SearchHistory history = new SearchHistory();

        history.setKeyword("백엔드");
        history.setLocation("서울");
        history.setJobCategory("개발");
        history.setCareerType("신입");
        history.setEmploymentType("정규직");
        history.setCertificate("정보처리기사");
        history.setMaxCommuteTime(60);

        when(searchHistoryRepository
                .findByUser_UserIdOrderBySearchedAtDesc(userId))
                .thenReturn(List.of(history));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(1, request.recentSearches().size());

        RecommendationContext.SearchCondition condition =
                request.recentSearches().get(0);

        assertEquals("백엔드", condition.keyword());
        assertEquals("서울", condition.location());
        assertEquals("개발", condition.jobCategory());
        assertEquals("신입", condition.careerType());
        assertEquals("정규직", condition.employmentType());
        assertEquals("정보처리기사", condition.certificate());
        assertEquals(60, condition.maxCommuteTime());

        assertTrue(request.certificates().isEmpty());
    }

    @Test
    void favoriteJobInformationIsIncluded() {

        Job job = mock(Job.class);

        when(job.getTitle())
                .thenReturn("신입 백엔드 개발자");

        when(job.getJobCategory())
                .thenReturn("개발");

        Favorite favorite = mock(Favorite.class);

        when(favorite.getJob())
                .thenReturn(job);

        when(favoriteRepository.findByUser_UserId(userId))
                .thenReturn(List.of(favorite));

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(1, request.favorites().size());

        RecommendationContext.FavoriteJob favoriteJob =
                request.favorites().get(0);

        assertEquals("신입 백엔드 개발자", favoriteJob.title());
        assertEquals("개발", favoriteJob.jobCategory());
    }

    @Test
    void jobsWithinMaxCommuteTimeAreIncluded() {

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(7, request.candidateJobs().size());

        assertTrue(request.candidateJobs().stream()
                .allMatch(job -> Integer.valueOf(40).equals(job.commuteTime())));
    }

    @Test
    void jobsEqualToMaxCommuteTimeAreIncluded() {

        when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenReturn(60);

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(7, request.candidateJobs().size());

        assertTrue(request.candidateJobs().stream()
                .allMatch(job -> Integer.valueOf(60).equals(job.commuteTime())));
    }

    @Test
    void jobsExceedingMaxCommuteTimeAreExcluded() {

        when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenReturn(70);

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertTrue(request.candidateJobs().isEmpty());
    }

    @Test
    void jobsWithoutCommuteTimeAreExcluded() {

        when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenReturn(null);

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertTrue(request.candidateJobs().isEmpty());
    }

    @Test
    void recommendationsWithoutMaxCommuteTimeDoNotCallTransitApi() {

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        data.user().setMaxCommuteTime(null);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertNull(request.maxCommuteTime());

        assertEquals(7, request.candidateJobs().size());

        assertTrue(request.candidateJobs().stream()
                .allMatch(job -> job.commuteTime() == null));

        verifyNoInteractions(commuteTimeService);
    }

    @Test
    void sameDestinationCommuteTimeIsReused() {

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(7, request.candidateJobs().size());

        verify(commuteTimeService, times(1))
                .getDepartureCoordinate(any(User.class));

        verify(commuteTimeService, times(1))
                .calculateCommuteTime(
                        any(Coordinate.class),
                        any(Job.class)
                );
    }

    @Test
    void commuteApiCallsAreLimitedToFive() {

        List<Job> jobs = LongStream.rangeClosed(1, 7)
                .mapToObj(id -> {
                    Job job = createJob(id);

                    lenient().when(job.getLatitude())
                            .thenReturn(
                                    BigDecimal.valueOf(37.49 + id * 0.01)
                            );

                    return job;
                })
                .toList();

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationData data =
                recommendationService.getRecommendationData(userId);

        RecommendationContext request =
                recommendationService.createRecommendationContext(data);

        assertEquals(5, request.candidateJobs().size());

        verify(commuteTimeService, times(5))
                .calculateCommuteTime(
                        any(Coordinate.class),
                        any(Job.class)
                );
    }

    @Test
    void emptyCandidatesDoNotCallGemini() {

        when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenReturn(70);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        assertTrue(response.getRecommendations().isEmpty());

        verifyNoInteractions(geminiService);
    }

    @Test
    void recommendationResponseIncludesCommuteTime() {
        List<Job> jobs = List.of(
                createMatchingJob(1L, "프론트엔드 개발자", "서울")
        );

        when(jobRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(jobs);

        RecommendationResponse response =
                recommendationService.generateRecommendations(userId);

        assertEquals(1, response.getRecommendations().size());

        RecommendationJobResponse job =
                response.getRecommendations().get(0);

        assertEquals(1L, job.getJobId());
        assertEquals(40, job.getCommuteTime());
        assertTrue(job.getReason().contains("40분"));

        verifyNoInteractions(geminiService);
    }

    @Test
    void transitApiFailureThrowsApiException() {

        when(commuteTimeService.calculateCommuteTime(
                any(Coordinate.class),
                any(Job.class)
        )).thenThrow(new RestClientException("API connection failed"));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> recommendationService.generateRecommendations(userId)
        );

        assertEquals(
                "현재 대중교통 이동시간을 확인할 수 없습니다. 잠시 후 다시 시도해 주세요.",
                exception.getMessage()
        );

        verifyNoInteractions(geminiService);
    }
}
