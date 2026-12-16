package com.honjob.repository;

import com.honjob.entity.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    List<Certificate> findByUser_UserId(Long userId);

    void deleteByUser_UserId(Long userId);

    boolean existsByUser_UserIdAndCertificateName(
            Long userId,
            String certificateName
    );

    Optional<Certificate> findByCertificateIdAndUser_UserId(
            Long certificateId,
            Long userId
    );
}
