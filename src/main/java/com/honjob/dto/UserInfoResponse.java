package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class UserInfoResponse {

    private Long userId;
    private String username;
    private String email;
    private String phoneNumber;
    private String location;
    private String departureAddress;
    private Integer maxCommuteTime;
    private LocalDateTime createdAt;
    private boolean socialMember;
}