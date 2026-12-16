package com.honjob.service;

import com.honjob.repository.FavoriteRepository;
import com.honjob.repository.UserRepository;
import com.honjob.repository.JobRepository;
import com.honjob.dto.FavoriteRequest;
import com.honjob.dto.FavoriteResponse;
import com.honjob.entity.User;
import com.honjob.entity.Job;
import com.honjob.entity.Favorite;
import com.honjob.exception.ApiException;
import com.honjob.dto.FavoriteListResponse;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;

    public FavoriteService(FavoriteRepository favoriteRepository,
                           UserRepository userRepository,
                           JobRepository jobRepository) {
        this.favoriteRepository = favoriteRepository;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
    }

    public FavoriteResponse addFavorite(Long userId, FavoriteRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        Job job = jobRepository.findById(request.getJobId())
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "JOB_NOT_FOUND",
                        "채용공고를 찾을 수 없습니다."
                ));

        if (favoriteRepository.existsByUser_UserIdAndJob_JobId(
                userId, request.getJobId())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ALREADY_FAVORITED",
                    "이미 즐겨찾기에 등록된 채용공고입니다."
            );
        }

        Favorite favorite = new Favorite();
        favorite.setUser(user);
        favorite.setJob(job);

        Favorite savedFavorite = favoriteRepository.save(favorite);

        return new FavoriteResponse(
                savedFavorite.getFavoriteId(),
                savedFavorite.getJob().getJobId()
        );
    }

    public List<FavoriteListResponse> getFavorites(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "USER_NOT_FOUND",
                    "사용자를 찾을 수 없습니다."
            );
        }

        return favoriteRepository.findByUser_UserId(userId)
                .stream()
                .map(favorite -> new FavoriteListResponse(
                        favorite.getFavoriteId(),
                        favorite.getJob().getJobId(),
                        favorite.getJob().getTitle(),
                        favorite.getJob().getCompanyName(),
                        favorite.getJob().getLocation(),
                        favorite.getJob().getCareerType(),
                        favorite.getJob().getEmploymentType(),
                        favorite.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public void deleteFavorite(Long userId, Long jobId) {
        if (!favoriteRepository.existsByUser_UserIdAndJob_JobId(userId, jobId)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "FAVORITE_NOT_FOUND",
                    "즐겨찾기를 찾을 수 없습니다."
            );
        }

        favoriteRepository.deleteByUser_UserIdAndJob_JobId(userId, jobId);
    }
}
