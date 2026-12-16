package com.honjob.controller;

import com.honjob.service.JobService;
import com.honjob.dto.JobResponse;
import com.honjob.response.ApiResponse;
import com.honjob.dto.JobPageResponse;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
public class JobController {
    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping("/jobs")
    public ApiResponse<JobPageResponse> getJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String jobCategory,
            @RequestParam(required = false) String careerType,
            @RequestParam(required = false) String employmentType,
            @RequestParam(required = false) String certificate,
            @RequestParam(required = false) Integer maxCommuteTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            Authentication authentication
    ) {
        Long userId = null;

        if (authentication != null && authentication.getPrincipal() instanceof Long) {
            userId = (Long) authentication.getPrincipal();
        }

        JobPageResponse jobs = jobService.getJobsPage(
                keyword,
                location,
                jobCategory,
                careerType,
                employmentType,
                certificate,
                maxCommuteTime,
                userId,
                page,
                size
        );

        return new ApiResponse<>(
                true,
                "채용공고 조회에 성공했습니다.",
                jobs
        );
    }

    @GetMapping("/jobs/{jobId}")
    public ApiResponse<JobResponse> getJob(@PathVariable Long jobId) {
        JobResponse job = jobService.getJob(jobId);

        return new ApiResponse<>(
                true,
                "채용공고 상세 조회에 성공했습니다.",
                job
        );
    }
}
