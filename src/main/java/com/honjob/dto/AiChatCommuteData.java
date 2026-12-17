package com.honjob.dto;

import java.util.List;

public record AiChatCommuteData(
        Integer maxCommuteTime,
        Double startLatitude,
        Double startLongitude,
        List<AiChatCommuteCandidate> candidates
) {
}