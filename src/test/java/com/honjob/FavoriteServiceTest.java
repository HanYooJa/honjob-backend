package com.honjob;

import com.honjob.dto.FavoriteRequest;
import com.honjob.entity.Favorite;
import com.honjob.entity.Job;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.FavoriteRepository;
import com.honjob.repository.JobRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.FavoriteService;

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
class FavoriteServiceTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private FavoriteService favoriteService;

    private final Long userId = 1L;
    private final Long otherUserId = 2L;
    private final Long jobId = 10L;
    private final Long favoriteId = 100L;

    private User user;
    private Job job;
    private Favorite favorite;
    private FavoriteRequest request;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(userId);

        job = new Job();
        job.setJobId(jobId);
        job.setTitle("신입 백엔드 개발자");
        job.setCompanyName("테스트 기업");
        job.setLocation("서울");
        job.setCareerType("신입");
        job.setEmploymentType("정규직");

        favorite = new Favorite();
        favorite.setFavoriteId(favoriteId);
        favorite.setUser(user);
        favorite.setJob(job);
        favorite.setCreatedAt(LocalDateTime.now());

        request = new FavoriteRequest();
        request.setJobId(jobId);
    }

    @Test
    void addOwnFavoriteSuccessfully() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(jobRepository.findById(jobId))
                .thenReturn(Optional.of(job));

        when(favoriteRepository
                .existsByUser_UserIdAndJob_JobId(userId, jobId))
                .thenReturn(false);

        when(favoriteRepository.save(any(Favorite.class)))
                .thenAnswer(invocation -> {
                    Favorite saved = invocation.getArgument(0);

                    assertEquals(userId, saved.getUser().getUserId());
                    assertEquals(jobId, saved.getJob().getJobId());

                    saved.setFavoriteId(favoriteId);
                    return saved;
                });

        var response = favoriteService.addFavorite(userId, request);

        assertNotNull(response);

        verify(favoriteRepository).save(any(Favorite.class));
    }

    @Test
    void duplicateFavoriteThrowsException() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(jobRepository.findById(jobId))
                .thenReturn(Optional.of(job));

        when(favoriteRepository
                .existsByUser_UserIdAndJob_JobId(userId, jobId))
                .thenReturn(true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> favoriteService.addFavorite(userId, request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertEquals("ALREADY_FAVORITED", exception.getErrorCode());

        verify(favoriteRepository, never())
                .save(any(Favorite.class));
    }

    @Test
    void getOwnFavoritesSuccessfully() {
        when(userRepository.existsById(userId))
                .thenReturn(true);

        when(favoriteRepository.findByUser_UserId(userId))
                .thenReturn(List.of(favorite));

        var response = favoriteService.getFavorites(userId);

        assertEquals(1, response.size());

        verify(userRepository).existsById(userId);

        verify(favoriteRepository)
                .findByUser_UserId(userId);
    }

    @Test
    void deleteOwnFavoriteSuccessfully() {
        when(favoriteRepository
                .existsByUser_UserIdAndJob_JobId(userId, jobId))
                .thenReturn(true);

        favoriteService.deleteFavorite(userId, jobId);

        verify(favoriteRepository)
                .deleteByUser_UserIdAndJob_JobId(userId, jobId);
    }

    @Test
    void deleteOtherUsersFavoriteThrowsException() {
        when(favoriteRepository
                .existsByUser_UserIdAndJob_JobId(otherUserId, jobId))
                .thenReturn(false);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> favoriteService.deleteFavorite(otherUserId, jobId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("FAVORITE_NOT_FOUND", exception.getErrorCode());

        verify(favoriteRepository, never())
                .deleteByUser_UserIdAndJob_JobId(
                        anyLong(), anyLong());
    }

    @Test
    void deleteMissingFavoriteThrowsException() {
        Long missingJobId = 999L;

        when(favoriteRepository
                .existsByUser_UserIdAndJob_JobId(userId, missingJobId))
                .thenReturn(false);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> favoriteService.deleteFavorite(userId, missingJobId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals("FAVORITE_NOT_FOUND", exception.getErrorCode());

        verify(favoriteRepository, never())
                .deleteByUser_UserIdAndJob_JobId(
                        anyLong(), anyLong());
    }
}