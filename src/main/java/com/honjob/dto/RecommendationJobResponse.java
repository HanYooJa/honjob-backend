package com.honjob.dto;

import java.time.LocalDate;

public class RecommendationJobResponse {

    private Long jobId;
    private String title;
    private String companyName;
    private String location;
    private String careerType;
    private String reason;
    private String employmentType;
    private LocalDate deadline;
    private Integer commuteTime;

    public RecommendationJobResponse(
            Long jobId,
            String title,
            String companyName,
            String location,
            String careerType,
            String reason
    ) {
        this(
                jobId,
                title,
                companyName,
                location,
                careerType,
                reason,
                null,
                null
        );
    }

    public RecommendationJobResponse(
            Long jobId,
            String title,
            String companyName,
            String location,
            String careerType,
            String reason,
            String employmentType,
            LocalDate deadline
    ) {
        this(
                jobId,
                title,
                companyName,
                location,
                careerType,
                reason,
                employmentType,
                deadline,
                null
        );
    }

    public RecommendationJobResponse(
            Long jobId,
            String title,
            String companyName,
            String location,
            String careerType,
            String reason,
            String employmentType,
            LocalDate deadline,
            Integer commuteTime
    ) {
        this.jobId = jobId;
        this.title = title;
        this.companyName = companyName;
        this.location = location;
        this.careerType = careerType;
        this.reason = reason;
        this.employmentType = employmentType;
        this.deadline = deadline;
        this.commuteTime = commuteTime;
    }

    public Long getJobId() {
        return jobId;
    }

    public String getTitle() {
        return title;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getLocation() {
        return location;
    }

    public String getCareerType() {
        return careerType;
    }

    public String getReason() {
        return reason;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public Integer getCommuteTime() {
        return commuteTime;
    }
}