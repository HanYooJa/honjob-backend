package com.honjob.dto;

public record AiChatJobResponse(
        Long jobId,
        String title,
        String companyName,
        String location,
        String careerType,
        Integer commuteTime,
        String reason
) {
}
