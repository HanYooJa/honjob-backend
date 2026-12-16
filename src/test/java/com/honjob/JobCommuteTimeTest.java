package com.honjob;

import com.honjob.dto.JobSearchResult;
import com.honjob.entity.Job;
import com.honjob.entity.User;
import com.honjob.repository.JobRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.JobService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@EnabledIfSystemProperty(
        named = "external.api.test",
        matches = "true"
)
class JobCommuteTimeTest {

    @Autowired
    private JobService jobService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Test
    void commuteTimeTest() {

        String uniqueKey = UUID.randomUUID().toString();

        // 테스트 사용자 생성
        User user = new User();
        user.setEmail(uniqueKey + "@example.com");
        user.setUsername("test-" + uniqueKey);
        user.setLocation("서울");
        user.setDepartureAddress("서울특별시 중구 세종대로 110");
        user.setDesiredJob("백엔드 개발자");
        user.setMaxCommuteTime(60);

        User savedUser = userRepository.saveAndFlush(user);

        // 테스트 채용공고 생성
        Job job = new Job();
        job.setCompanyName("테스트 회사");
        job.setTitle("백엔드 개발자 " + uniqueKey);
        job.setJobCategory("개발");
        job.setCareerType("신입");
        job.setEmploymentType("정규직");
        job.setLocation("서울특별시 강남구");
        job.setLatitude(new BigDecimal("37.4979420"));
        job.setLongitude(new BigDecimal("127.0276210"));
        job.setRequiredSkills("Java, Spring Boot, MySQL");

        Job savedJob = jobRepository.saveAndFlush(job);

        // 출퇴근 시간 조건 검색
        List<JobSearchResult> results = jobService.searchJobs(
                uniqueKey,
                "서울",
                "개발",
                "신입",
                "정규직",
                60,
                savedUser.getUserId()
        );

        // 검색 결과 검증
        assertEquals(1, results.size());

        JobSearchResult result = results.get(0);

        assertEquals(savedJob.getJobId(), result.jobId());
        assertNotNull(result.commuteTime());
        assertTrue(result.commuteTime() > 0);
        assertTrue(result.commuteTime() <= 60);

        System.out.println("채용공고: " + result.title());
        System.out.println(
                "대중교통 이동시간: " + result.commuteTime() + "분"
        );
    }
}