package com.honjob;

import com.honjob.dto.CertificateRequest;
import com.honjob.entity.Certificate;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.CertificateRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.CertificateService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CertificateServiceTest {

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CertificateService certificateService;

    private final Long userId = 1L;
    private final Long otherUserId = 2L;
    private final Long certificateId = 10L;

    private User user;
    private Certificate certificate;
    private CertificateRequest request;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(userId);

        certificate = new Certificate();
        certificate.setCertificateId(certificateId);
        certificate.setUser(user);
        certificate.setCertificateName("정보처리기사");
        certificate.setIssuer("한국산업인력공단");
        certificate.setAcquiredDate(LocalDate.of(2026, 6, 1));
        certificate.setCreatedAt(LocalDateTime.now());
        certificate.setUpdatedAt(certificate.getCreatedAt());

        request = mock(CertificateRequest.class);
    }

    @Test
    void getOwnCertificatesSuccessfully() {
        when(userRepository.existsById(userId))
                .thenReturn(true);

        when(certificateRepository.findByUser_UserId(userId))
                .thenReturn(List.of(certificate));

        var response = certificateService.getCertificates(userId);

        assertEquals(1, response.size());

        verify(userRepository).existsById(userId);

        verify(certificateRepository)
                .findByUser_UserId(userId);
    }

    @Test
    void updateOwnCertificateSuccessfully() {
        when(certificateRepository
                .findByCertificateIdAndUser_UserId(
                        certificateId, userId))
                .thenReturn(Optional.of(certificate));

        when(request.getName())
                .thenReturn("정보처리기사");

        when(request.getIssuedBy())
                .thenReturn("한국산업인력공단");

        when(request.getIssuedAt())
                .thenReturn(LocalDate.of(2026, 6, 2));

        when(certificateRepository.save(certificate))
                .thenReturn(certificate);

        certificateService.updateCertificate(
                userId, certificateId, request);

        assertEquals(
                LocalDate.of(2026, 6, 2),
                certificate.getAcquiredDate()
        );

        assertEquals(userId, certificate.getUser().getUserId());

        verify(certificateRepository).save(certificate);
    }

    @Test
    void updateOtherUsersCertificateThrowsException() {
        when(certificateRepository
                .findByCertificateIdAndUser_UserId(
                        certificateId, otherUserId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> certificateService.updateCertificate(
                        otherUserId, certificateId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals(
                "CERTIFICATE_NOT_FOUND",
                exception.getErrorCode()
        );

        verify(certificateRepository, never())
                .save(any(Certificate.class));

        verify(certificateRepository, never())
                .saveAndFlush(any(Certificate.class));
    }

    @Test
    void deleteOwnCertificateSuccessfully() {
        when(certificateRepository
                .findByCertificateIdAndUser_UserId(
                        certificateId, userId))
                .thenReturn(Optional.of(certificate));

        certificateService.deleteCertificate(
                userId, certificateId);

        verify(certificateRepository).delete(certificate);
    }

    @Test
    void deleteOtherUsersCertificateThrowsException() {
        when(certificateRepository
                .findByCertificateIdAndUser_UserId(
                        certificateId, otherUserId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> certificateService.deleteCertificate(
                        otherUserId, certificateId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals(
                "CERTIFICATE_NOT_FOUND",
                exception.getErrorCode()
        );

        verify(certificateRepository, never())
                .delete(any(Certificate.class));
    }

    @Test
    void deleteMissingCertificateThrowsException() {
        Long missingCertificateId = 999L;

        when(certificateRepository
                .findByCertificateIdAndUser_UserId(
                        missingCertificateId, userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> certificateService.deleteCertificate(
                        userId, missingCertificateId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertEquals(
                "CERTIFICATE_NOT_FOUND",
                exception.getErrorCode()
        );

        verify(certificateRepository, never())
                .delete(any(Certificate.class));
    }
}