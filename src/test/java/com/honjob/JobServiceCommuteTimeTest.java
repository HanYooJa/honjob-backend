package com.honjob;

import com.honjob.dto.Coordinate;
import com.honjob.dto.JobSearchResult;
import com.honjob.entity.Job;
import com.honjob.entity.User;
import com.honjob.repository.JobRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.GeocodingService;
import com.honjob.service.JobService;
import com.honjob.service.TransitService;
import com.honjob.exception.ApiException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class JobServiceCommuteTimeTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GeocodingService geocodingService;

    @Mock
    private TransitService transitService;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        jobService = new JobService(
                jobRepository,
                userRepository,
                geocodingService,
                transitService
        );
    }

    @Test
    void commuteTimeWithinLimitTest() {
        List<JobSearchResult> results = searchWithCommuteTime(60);

        assertEquals(1, results.size());
        assertEquals(39, results.get(0).commuteTime());
    }

    @Test
    void commuteTimeExceedsLimitTest() {
        List<JobSearchResult> results = searchWithCommuteTime(1);

        assertTrue(results.isEmpty());
    }

    @Test
    void departureAddressTakesPriorityOverLocation() {
        Long userId = 6L;

        User user = new User();
        user.setLocation("서울 강남구");
        user.setDepartureAddress("경기도 고양시 덕양구 소원로 102");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Coordinate coordinate = mock(Coordinate.class);
        when(geocodingService.getCoordinate(
                user.getDepartureAddress()
        )).thenReturn(coordinate);

        when(jobRepository.findAll())
                .thenReturn(List.of());

        jobService.searchJobs(
                null, null, null, null, null,
                60, userId
        );

        verify(geocodingService)
                .getCoordinate(user.getDepartureAddress());

        verify(geocodingService, never())
                .getCoordinate(user.getLocation());
    }

    @Test
    void locationUsedWhenDepartureAddressIsMissing() {
        Long userId = 6L;

        User user = new User();
        user.setLocation("서울 강남구");
        user.setDepartureAddress(null);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Coordinate coordinate = mock(Coordinate.class);

        when(geocodingService.getCoordinate(user.getLocation()))
                .thenReturn(coordinate);

        when(jobRepository.findAll())
                .thenReturn(List.of());

        jobService.searchJobs(
                null, null, null, null, null,
                60, userId
        );

        verify(geocodingService)
                .getCoordinate(user.getLocation());
    }

    @Test
    void missingDepartureAddressAndLocationThrowsException() {
        Long userId = 6L;

        User user = new User();
        user.setLocation(null);
        user.setDepartureAddress(null);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> jobService.searchJobs(
                        null, null, null, null, null,
                        60, userId
                )
        );

        assertEquals(
                "LOCATION_REQUIRED",
                exception.getErrorCode()
        );

        verifyNoInteractions(geocodingService, transitService);
    }

    private List<JobSearchResult> searchWithCommuteTime(
            int maxCommuteTime
    ) {
        Long userId = 6L;

        User user = mock(User.class);
        when(user.getLocation()).thenReturn("서울 강남구");
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Coordinate coordinate = mock(Coordinate.class);
        when(coordinate.getLongitude()).thenReturn(127.0);
        when(coordinate.getLatitude()).thenReturn(37.5);

        when(geocodingService.getCoordinate("서울 강남구"))
                .thenReturn(coordinate);

        Job job = mock(Job.class);
        when(job.getLatitude())
                .thenReturn(BigDecimal.valueOf(37.6));
        when(job.getLongitude())
                .thenReturn(BigDecimal.valueOf(127.1));

        when(jobRepository.findAll())
                .thenReturn(List.of(job));

        when(transitService.getTransitTime(
                anyDouble(),
                anyDouble(),
                anyDouble(),
                anyDouble()
        )).thenReturn(39);

        return jobService.searchJobs(
                null,
                null,
                null,
                null,
                null,
                maxCommuteTime,
                userId
        );
    }
}
