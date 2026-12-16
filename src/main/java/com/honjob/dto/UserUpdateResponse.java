package com.honjob.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserUpdateResponse {

    private Long userId;
    private String username;
    private String email;
    private String phoneNumber;
    private String location;
    private String departureAddress;
    private Integer maxCommuteTime;
}