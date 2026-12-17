package com.honjob.dto;

import java.util.List;

public record CommuteCandidatesResponse(
        double startLatitude,
        double startLongitude,
        List<CommuteCandidateResponse> candidates
) {
}