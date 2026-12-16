package com.honjob.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SearchHistoryRequest {

    @Size(max = 255, message = "검색어는 255자 이하여야 합니다.")
    private String keyword;

    @Valid
    private Filters filters;

    @Getter
    @NoArgsConstructor
    public static class Filters {

        @Size(max = 100, message = "지역은 100자 이하여야 합니다.")
        private String location;

        @Size(max = 100, message = "직무는 100자 이하여야 합니다.")
        private String jobCategory;

        @Size(max = 20, message = "경력은 20자 이하여야 합니다.")
        private String careerType;

        @Size(max = 30, message = "고용 형태는 30자 이하여야 합니다.")
        private String employmentType;

        @Size(max = 100, message = "자격증은 100자 이하여야 합니다.")
        private String certificate;

        @Min(value = 1, message = "출퇴근 시간은 1분 이상이어야 합니다.")
        private Integer maxCommuteTime;
    }
}