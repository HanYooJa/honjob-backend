package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class JobListResponse {

    private Long jobId;
    private String title;
    private String companyName;
    private String location;
    private String careerType;
    private String jobCategory;
    private Integer commuteTime;
    private LocalDate deadline;
}