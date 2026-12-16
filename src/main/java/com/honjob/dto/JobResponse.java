package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class JobResponse {

    private Long jobId;
    private String companyName;
    private String title;
    private String jobCategory;
    private String careerType;
    private String employmentType;
    private String location;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String salary;
    private String description;
    private String requiredSkills;
    private String sourceUrl;
    private LocalDate deadline;
}
