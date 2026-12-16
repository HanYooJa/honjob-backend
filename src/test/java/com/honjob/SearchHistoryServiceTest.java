package com.honjob;

import com.honjob.dto.SearchHistoryRequest;
import com.honjob.entity.SearchHistory;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.SearchHistoryRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.SearchHistoryService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchHistoryServiceTest {

    @Mock
    private SearchHistoryRepository searchHistoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SearchHistoryService searchHistoryService;

    private final Long userId = 1L;
    private final Long otherUserId = 2L;
    private final Long searchHistoryId = 10L;

    private User user;
    private SearchHistory history;
    private SearchHistoryRequest request;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(userId);

        history = new SearchHistory();
        history.setSearchHistoryId(searchHistoryId);
        history.setUser(user);
        history.setKeyword("백엔드");
        history.setLocation("서울");
        history.setSearchedAt(LocalDateTime.now());

        request = mock(SearchHistoryRequest.class);
    }

    @Test
    void addOwnSearchHistorySuccessfully() {
        when(request.getKeyword())
                .thenReturn("백엔드");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(searchHistoryRepository.save(any(SearchHistory.class)))
                .thenAnswer(invocation -> {
                    SearchHistory saved = invocation.getArgument(0);

                    assertEquals(userId, saved.getUser().getUserId());
                    assertEquals("백엔드", saved.getKeyword());

                    saved.setSearchHistoryId(searchHistoryId);
                    return saved;
                });

        var response =
                searchHistoryService.addSearchHistory(userId, request);

        assertNotNull(response);

        verify(searchHistoryRepository)
                .save(any(SearchHistory.class));
    }

    @Test
    void addSearchHistoryWithFiltersOnlySuccessfully() {
        SearchHistoryRequest.Filters filters =
                mock(SearchHistoryRequest.Filters.class);

        when(request.getFilters())
                .thenReturn(filters);

        when(filters.getLocation())
                .thenReturn("서울");

        when(filters.getMaxCommuteTime())
                .thenReturn(60);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(searchHistoryRepository.save(any(SearchHistory.class)))
                .thenAnswer(invocation -> {
                    SearchHistory saved = invocation.getArgument(0);

                    assertEquals(userId, saved.getUser().getUserId());
                    assertEquals("서울", saved.getLocation());
                    assertEquals(60, saved.getMaxCommuteTime());
                    assertNull(saved.getKeyword());

                    saved.setSearchHistoryId(searchHistoryId);
                    return saved;
                });

        var response =
                searchHistoryService.addSearchHistory(userId, request);

        assertNotNull(response);

        verify(searchHistoryRepository)
                .save(any(SearchHistory.class));
    }

    @Test
    void emptySearchConditionThrowsException() {
        when(request.getKeyword())
                .thenReturn(" ");

        ApiException exception = assertThrows(
                ApiException.class,
                () -> searchHistoryService.addSearchHistory(
                        userId, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());

        assertEquals(
                "INVALID_SEARCH_CONDITION",
                exception.getErrorCode()
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(searchHistoryRepository);
    }

    @Test
    void getOwnSearchHistoriesSuccessfully() {
        when(userRepository.existsById(userId))
                .thenReturn(true);

        when(searchHistoryRepository
                .findByUser_UserIdOrderBySearchedAtDesc(userId))
                .thenReturn(List.of(history));

        var response =
                searchHistoryService.getSearchHistories(userId);

        assertEquals(1, response.size());

        verify(userRepository).existsById(userId);

        verify(searchHistoryRepository)
                .findByUser_UserIdOrderBySearchedAtDesc(userId);
    }

    @Test
    void deleteOwnSearchHistorySuccessfully() {
        when(searchHistoryRepository
                .findBySearchHistoryIdAndUser_UserId(
                        searchHistoryId, userId))
                .thenReturn(Optional.of(history));

        searchHistoryService.deleteSearchHistory(
                userId, searchHistoryId);

        verify(searchHistoryRepository).delete(history);
    }

    @Test
    void deleteOtherUsersSearchHistoryThrowsException() {
        when(searchHistoryRepository
                .findBySearchHistoryIdAndUser_UserId(
                        searchHistoryId, otherUserId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> searchHistoryService.deleteSearchHistory(
                        otherUserId, searchHistoryId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());

        assertEquals(
                "SEARCH_HISTORY_NOT_FOUND",
                exception.getErrorCode()
        );

        verify(searchHistoryRepository, never())
                .delete(any(SearchHistory.class));
    }

    @Test
    void deleteMissingSearchHistoryThrowsException() {
        Long missingHistoryId = 999L;

        when(searchHistoryRepository
                .findBySearchHistoryIdAndUser_UserId(
                        missingHistoryId, userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> searchHistoryService.deleteSearchHistory(
                        userId, missingHistoryId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());

        assertEquals(
                "SEARCH_HISTORY_NOT_FOUND",
                exception.getErrorCode()
        );

        verify(searchHistoryRepository, never())
                .delete(any(SearchHistory.class));
    }
}