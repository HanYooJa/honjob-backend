package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class SearchHistoryResponse {

    private Long searchHistoryId;
    private String keyword;
    private Filters filters;
    private LocalDateTime searchedAt;

    @Getter
    @AllArgsConstructor
    public static class Filters {
        private String location;
        private String jobCategory;
        private String careerType;
        private String employmentType;
        private String certificate;
        private Integer maxCommuteTime;
    }
}