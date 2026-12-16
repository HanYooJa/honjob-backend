package com.honjob.repository;

import com.honjob.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {

    List<SearchHistory> findByUser_UserIdOrderBySearchedAtDesc(Long userId);

    void deleteByUser_UserId(Long userId);

    Optional<SearchHistory> findBySearchHistoryIdAndUser_UserId(
            Long searchHistoryId,
            Long userId
    );
}