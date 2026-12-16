package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ResumeResponse {

    private Long resumeId;
    private String title;
    private String desiredJob;
    private String education;
    private String career;
    private String skills;
    private String certificates;
    private String introduction;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}