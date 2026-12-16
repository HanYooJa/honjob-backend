package com.honjob;

import com.honjob.dto.ResumeRequest;
import com.honjob.dto.ResumeResponse;
import com.honjob.entity.Resume;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.ResumeRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.ResumeService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ResumeService resumeService;

    private final Long userId = 1L;

    private User user;
    private Resume resume;
    private ResumeRequest request;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(userId);

        request = new ResumeRequest();
        request.setTitle("신입 웹 개발자 이력서");
        request.setDesiredJob("백엔드 개발자");
        request.setEducation("대학교 졸업");
        request.setCareer("신입");
        request.setSkills("Java, Spring Boot, MySQL");
        request.setCertificates("정보처리기사");
        request.setIntroduction("웹 개발자를 목표로 공부하고 있습니다.");

        resume = new Resume();
        resume.setResumeId(1L);
        resume.setUser(user);
        resume.setTitle(request.getTitle());
        resume.setDesiredJob(request.getDesiredJob());
        resume.setEducation(request.getEducation());
        resume.setCareer(request.getCareer());
        resume.setSkills(request.getSkills());
        resume.setCertificates(request.getCertificates());
        resume.setIntroduction(request.getIntroduction());
        resume.setCreatedAt(LocalDateTime.now());
        resume.setUpdatedAt(resume.getCreatedAt());
    }

    @Test
    void createResumeSuccessfully() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        when(resumeRepository.saveAndFlush(any(Resume.class)))
                .thenAnswer(invocation -> {
                    Resume savedResume = invocation.getArgument(0);
                    savedResume.setResumeId(1L);
                    return savedResume;
                });

        ResumeResponse response =
                resumeService.createResume(userId, request);

        assertEquals(1L, response.getResumeId());
        assertEquals(request.getTitle(), response.getTitle());
        assertEquals(request.getDesiredJob(), response.getDesiredJob());
        assertEquals(request.getEducation(), response.getEducation());
        assertEquals(request.getCareer(), response.getCareer());
        assertEquals(request.getSkills(), response.getSkills());
        assertEquals(request.getCertificates(), response.getCertificates());
        assertEquals(request.getIntroduction(), response.getIntroduction());

        verify(resumeRepository).saveAndFlush(any(Resume.class));
    }

    @Test
    void duplicateResumeThrowsException() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> resumeService.createResume(userId, request)
        );

        assertEquals("RESUME_ALREADY_EXISTS", exception.getErrorCode());

        verify(resumeRepository, never())
                .saveAndFlush(any(Resume.class));
    }

    @Test
    void createResumeWithUnknownUserThrowsException() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> resumeService.createResume(userId, request)
        );

        assertEquals("USER_NOT_FOUND", exception.getErrorCode());

        verifyNoInteractions(resumeRepository);
    }

    @Test
    void getResumeSuccessfully() {
        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        ResumeResponse response = resumeService.getResume(userId);

        assertEquals(resume.getResumeId(), response.getResumeId());
        assertEquals(resume.getTitle(), response.getTitle());
        assertEquals(resume.getSkills(), response.getSkills());
        assertEquals(resume.getCreatedAt(), response.getCreatedAt());
        assertEquals(resume.getUpdatedAt(), response.getUpdatedAt());
    }

    @Test
    void getMissingResumeThrowsException() {
        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> resumeService.getResume(userId)
        );

        assertEquals("RESUME_NOT_FOUND", exception.getErrorCode());
    }

    @Test
    void updateResumeSuccessfully() {
        request.setTitle("신입 풀스택 개발자 이력서");
        request.setDesiredJob("풀스택 개발자");
        request.setSkills("Java, Spring Boot, React, TypeScript");

        LocalDateTime originalCreatedAt = resume.getCreatedAt();

        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        when(resumeRepository.saveAndFlush(resume))
                .thenReturn(resume);

        ResumeResponse response =
                resumeService.updateResume(userId, request);

        assertEquals(1L, response.getResumeId());
        assertEquals(request.getTitle(), response.getTitle());
        assertEquals(request.getDesiredJob(), response.getDesiredJob());
        assertEquals(request.getSkills(), response.getSkills());
        assertEquals(originalCreatedAt, response.getCreatedAt());

        verify(resumeRepository).saveAndFlush(resume);
    }

    @Test
    void updateMissingResumeThrowsException() {
        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> resumeService.updateResume(userId, request)
        );

        assertEquals("RESUME_NOT_FOUND", exception.getErrorCode());

        verify(resumeRepository, never())
                .saveAndFlush(any(Resume.class));
    }

    @Test
    void deleteResumeSuccessfully() {
        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resume));

        resumeService.deleteResume(userId);

        verify(resumeRepository).delete(resume);
    }

    @Test
    void deleteMissingResumeThrowsException() {
        when(resumeRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> resumeService.deleteResume(userId)
        );

        assertEquals("RESUME_NOT_FOUND", exception.getErrorCode());

        verify(resumeRepository, never()).delete(any(Resume.class));
    }
}