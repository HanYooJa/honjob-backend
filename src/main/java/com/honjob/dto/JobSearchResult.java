package com.honjob.dto;

import java.time.LocalDate;

public record JobSearchResult(
        Long jobId,
        String title,
        String companyName,
        String location,
        String careerType,
        Integer commuteTime,
        String jobCategory,
        LocalDate deadline
) {
    public JobSearchResult(
            Long jobId,
            String title,
            String companyName,
            String location,
            String careerType,
            Integer commuteTime,
            String jobCategory
    ) {
        this(
                jobId,
                title,
                companyName,
                location,
                careerType,
                commuteTime,
                jobCategory,
                null
        );
    }
}