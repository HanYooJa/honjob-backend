package com.honjob.repository;

import com.honjob.entity.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;


public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    boolean existsByUser_UserIdAndJob_JobId(Long userId, Long jobId);

    List<Favorite> findByUser_UserId(Long userId);

    void deleteByUser_UserIdAndJob_JobId(Long userId, Long jobId);

    void deleteByUser_UserId(Long userId);
}
