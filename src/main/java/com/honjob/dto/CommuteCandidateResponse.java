package com.honjob.dto;

public record CommuteCandidateResponse(
        Long jobId,
        String title,
        String companyName,
        String location,
        String careerType,
        String employmentType,
        String jobCategory,
        String deadline,
        double latitude,
        double longitude
) {
}