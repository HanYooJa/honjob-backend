package com.honjob.repository;

import com.honjob.entity.PasswordResetToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByUser_UserId(Long userId);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Query(
            value = "SELECT * FROM password_reset_tokens WHERE token_hash = :tokenHash FOR UPDATE",
            nativeQuery = true
    )
    Optional<PasswordResetToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Query("SELECT t.user.userId FROM PasswordResetToken t WHERE t.tokenHash = :tokenHash")
    Optional<Long> findUserIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );

    void deleteByUser_UserId(Long userId);
}