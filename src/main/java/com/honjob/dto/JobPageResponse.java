package com.honjob.dto;

import java.util.List;

public record JobPageResponse(
        List<JobListResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}