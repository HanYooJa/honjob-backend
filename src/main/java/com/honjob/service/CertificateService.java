package com.honjob.service;

import com.honjob.dto.CertificateCreateResponse;
import com.honjob.dto.CertificateRequest;
import com.honjob.dto.CertificateResponse;
import com.honjob.entity.Certificate;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.CertificateRepository;
import com.honjob.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final UserRepository userRepository;

    public CertificateService(CertificateRepository certificateRepository,
                              UserRepository userRepository) {
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
    }

    public CertificateCreateResponse addCertificate(
            Long userId,
            CertificateRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        if (certificateRepository.existsByUser_UserIdAndCertificateName(
                userId, request.getName())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "DUPLICATE_CERTIFICATE",
                    "이미 등록된 자격증입니다."
            );
        }

        Certificate certificate = new Certificate();
        certificate.setUser(user);
        certificate.setCertificateName(request.getName());
        certificate.setIssuer(request.getIssuedBy());
        certificate.setAcquiredDate(request.getIssuedAt());
        certificate.setExpiresAt(request.getExpiresAt());

        Certificate savedCertificate = certificateRepository.save(certificate);

        return new CertificateCreateResponse(
                savedCertificate.getCertificateId(),
                savedCertificate.getCertificateName()
        );
    }

    public List<CertificateResponse> getCertificates(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "USER_NOT_FOUND",
                    "사용자를 찾을 수 없습니다."
            );
        }

        return certificateRepository.findByUser_UserId(userId)
                .stream()
                .map(certificate -> new CertificateResponse(
                        certificate.getCertificateId(),
                        certificate.getCertificateName(),
                        certificate.getIssuer(),
                        certificate.getAcquiredDate(),
                        certificate.getExpiresAt()
                ))
                .toList();
    }

    public void updateCertificate(
            Long userId,
            Long certificateId,
            CertificateRequest request) {

        Certificate certificate =
                certificateRepository.findByCertificateIdAndUser_UserId(
                                certificateId,
                                userId
                        )
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.NOT_FOUND,
                                "CERTIFICATE_NOT_FOUND",
                                "자격증을 찾을 수 없습니다."
                        ));

        if (!certificate.getCertificateName().equals(request.getName())
                && certificateRepository.existsByUser_UserIdAndCertificateName(
                userId, request.getName())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "DUPLICATE_CERTIFICATE",
                    "이미 등록된 자격증입니다."
            );
        }

        certificate.setCertificateName(request.getName());
        certificate.setIssuer(request.getIssuedBy());
        certificate.setAcquiredDate(request.getIssuedAt());
        certificate.setExpiresAt(request.getExpiresAt());

        certificateRepository.save(certificate);
    }

    public void deleteCertificate(
            Long userId,
            Long certificateId) {

        Certificate certificate =
                certificateRepository.findByCertificateIdAndUser_UserId(
                                certificateId,
                                userId
                        )
                        .orElseThrow(() -> new ApiException(
                                HttpStatus.NOT_FOUND,
                                "CERTIFICATE_NOT_FOUND",
                                "자격증을 찾을 수 없습니다."
                        ));

        certificateRepository.delete(certificate);
    }
}