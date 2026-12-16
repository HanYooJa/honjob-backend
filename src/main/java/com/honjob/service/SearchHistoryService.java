package com.honjob.service;

import com.honjob.dto.SearchHistoryRequest;
import com.honjob.dto.SearchHistoryResponse;
import com.honjob.entity.SearchHistory;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.SearchHistoryRepository;
import com.honjob.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SearchHistoryService {

    private final SearchHistoryRepository searchHistoryRepository;
    private final UserRepository userRepository;

    public SearchHistoryService(
            SearchHistoryRepository searchHistoryRepository,
            UserRepository userRepository
    ) {
        this.searchHistoryRepository = searchHistoryRepository;
        this.userRepository = userRepository;
    }

    public SearchHistoryResponse addSearchHistory(
            Long userId,
            SearchHistoryRequest request
    ) {
        SearchHistoryRequest.Filters requestFilters = request.getFilters();

        boolean keywordEmpty =
                request.getKeyword() == null || request.getKeyword().isBlank();

        boolean filtersEmpty =
                requestFilters == null ||
                        (
                                (requestFilters.getLocation() == null || requestFilters.getLocation().isBlank()) &&
                                        (requestFilters.getJobCategory() == null || requestFilters.getJobCategory().isBlank()) &&
                                        (requestFilters.getCareerType() == null || requestFilters.getCareerType().isBlank()) &&
                                        (requestFilters.getEmploymentType() == null || requestFilters.getEmploymentType().isBlank()) &&
                                        (requestFilters.getCertificate() == null || requestFilters.getCertificate().isBlank()) &&
                                        requestFilters.getMaxCommuteTime() == null
                        );

        if (keywordEmpty && filtersEmpty) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SEARCH_CONDITION",
                    "검색어와 검색 조건을 하나 이상 입력해주세요."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        SearchHistory searchHistory = new SearchHistory();
        searchHistory.setUser(user);
        searchHistory.setKeyword(request.getKeyword());

        if (requestFilters != null) {
            searchHistory.setLocation(requestFilters.getLocation());
            searchHistory.setJobCategory(requestFilters.getJobCategory());
            searchHistory.setCareerType(requestFilters.getCareerType());
            searchHistory.setEmploymentType(requestFilters.getEmploymentType());
            searchHistory.setCertificate(requestFilters.getCertificate());
            searchHistory.setMaxCommuteTime(requestFilters.getMaxCommuteTime());
        }

        SearchHistory savedHistory =
                searchHistoryRepository.save(searchHistory);

        SearchHistoryResponse.Filters responseFilters =
                new SearchHistoryResponse.Filters(
                        savedHistory.getLocation(),
                        savedHistory.getJobCategory(),
                        savedHistory.getCareerType(),
                        savedHistory.getEmploymentType(),
                        savedHistory.getCertificate(),
                        savedHistory.getMaxCommuteTime()
                );

        return new SearchHistoryResponse(
                savedHistory.getSearchHistoryId(),
                savedHistory.getKeyword(),
                responseFilters,
                savedHistory.getSearchedAt()
        );
    }

    public List<SearchHistoryResponse> getSearchHistories(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "USER_NOT_FOUND",
                    "사용자를 찾을 수 없습니다."
            );
        }

        return searchHistoryRepository
                .findByUser_UserIdOrderBySearchedAtDesc(userId)
                .stream()
                .map(history -> {

                    SearchHistoryResponse.Filters responseFilters =
                            new SearchHistoryResponse.Filters(
                                    history.getLocation(),
                                    history.getJobCategory(),
                                    history.getCareerType(),
                                    history.getEmploymentType(),
                                    history.getCertificate(),
                                    history.getMaxCommuteTime()
                            );

                    return new SearchHistoryResponse(
                            history.getSearchHistoryId(),
                            history.getKeyword(),
                            responseFilters,
                            history.getSearchedAt()
                    );
                })
                .toList();
    }

    public void deleteSearchHistory(
            Long userId,
            Long searchHistoryId
    ) {
        SearchHistory history = searchHistoryRepository
                .findBySearchHistoryIdAndUser_UserId(
                        searchHistoryId,
                        userId
                )
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "SEARCH_HISTORY_NOT_FOUND",
                        "검색 기록을 찾을 수 없습니다."
                ));

        searchHistoryRepository.delete(history);
    }
}