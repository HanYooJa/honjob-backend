package com.honjob.dto;

import lombok.Getter;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class FavoriteListResponse {

    private Long favoriteId;
    private Long jobId;
    private String title;
    private String companyName;
    private String location;
    private String careerType;
    private String employmentType;
    private LocalDateTime createdAt;
}
