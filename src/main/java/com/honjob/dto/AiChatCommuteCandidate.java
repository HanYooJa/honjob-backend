package com.honjob.dto;

public record AiChatCommuteCandidate(
        AiChatJobResponse job,
        Double latitude,
        Double longitude
) {
}