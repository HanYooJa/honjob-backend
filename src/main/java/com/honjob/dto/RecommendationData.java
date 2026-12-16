package com.honjob.dto;

import com.honjob.entity.User;
import com.honjob.entity.Resume;
import com.honjob.entity.Certificate;
import com.honjob.entity.SearchHistory;
import com.honjob.entity.Favorite;
import com.honjob.entity.Job;

import java.util.List;

public record RecommendationData(
        User user,
        Resume resume,
        List<Certificate> certificates,
        List<SearchHistory> searchHistories,
        List<Favorite> favorites,
        List<Job> jobs
) {
}
