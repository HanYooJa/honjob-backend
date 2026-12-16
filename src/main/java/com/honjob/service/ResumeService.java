package com.honjob.service;

import com.honjob.dto.ResumeRequest;
import com.honjob.dto.ResumeResponse;
import com.honjob.entity.Resume;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.ResumeRepository;
import com.honjob.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;

    public ResumeService(ResumeRepository resumeRepository,
                         UserRepository userRepository) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ResumeResponse getResume(Long userId) {

        Resume resume = findResume(userId);

        return toResponse(resume);
    }

    @Transactional
    public ResumeResponse createResume(Long userId, ResumeRequest request) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다."
                ));

        if (resumeRepository.findByUser_UserId(userId).isPresent()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "RESUME_ALREADY_EXISTS",
                    "이미 등록된 이력서가 있습니다."
            );
        }

        Resume resume = new Resume();

        resume.setUser(user);
        applyRequest(resume, request);

        Resume savedResume = resumeRepository.saveAndFlush(resume);

        return toResponse(savedResume);
    }

    @Transactional
    public ResumeResponse updateResume(Long userId, ResumeRequest request) {

        Resume resume = findResume(userId);

        applyRequest(resume, request);

        Resume savedResume = resumeRepository.saveAndFlush(resume);

        return toResponse(savedResume);
    }

    @Transactional
    public void deleteResume(Long userId) {

        Resume resume = findResume(userId);

        resumeRepository.delete(resume);
    }

    private Resume findResume(Long userId) {

        return resumeRepository.findByUser_UserId(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "RESUME_NOT_FOUND",
                        "등록된 이력서를 찾을 수 없습니다."
                ));
    }

    private void applyRequest(Resume resume, ResumeRequest request) {

        resume.setTitle(request.getTitle());
        resume.setDesiredJob(request.getDesiredJob());
        resume.setEducation(request.getEducation());
        resume.setCareer(request.getCareer());
        resume.setSkills(request.getSkills());
        resume.setCertificates(request.getCertificates());
        resume.setIntroduction(request.getIntroduction());
    }

    private ResumeResponse toResponse(Resume resume) {

        return new ResumeResponse(
                resume.getResumeId(),
                resume.getTitle(),
                resume.getDesiredJob(),
                resume.getEducation(),
                resume.getCareer(),
                resume.getSkills(),
                resume.getCertificates(),
                resume.getIntroduction(),
                resume.getCreatedAt(),
                resume.getUpdatedAt()
        );
    }
}