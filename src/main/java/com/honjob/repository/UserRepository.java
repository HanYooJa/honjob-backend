package com.honjob.repository;

import com.honjob.entity.User;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    Optional<User> findByEmail(String email);

    @Query(
            value = "SELECT * FROM users WHERE email = :email FOR UPDATE",
            nativeQuery = true
    )
    Optional<User> findByEmailForUpdate(@Param("email") String email);

    @Query(
            value = "SELECT * FROM users WHERE user_id = :userId FOR UPDATE",
            nativeQuery = true
    )
    Optional<User> findByIdForUpdate(@Param("userId") Long userId);
}