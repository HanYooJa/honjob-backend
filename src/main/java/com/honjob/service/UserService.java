package com.honjob.service;

import com.honjob.entity.User;
import com.honjob.dto.SignUpRequest;
import com.honjob.dto.SignUpResponse;
import com.honjob.repository.UserRepository;
import com.honjob.exception.ApiException;
import com.honjob.dto.UserInfoResponse;
import com.honjob.dto.UserUpdateRequest;
import com.honjob.dto.UserUpdateResponse;
import com.honjob.repository.FavoriteRepository;
import com.honjob.repository.SearchHistoryRepository;
import com.honjob.repository.CertificateRepository;
import com.honjob.dto.UserDeleteResponse;
import com.honjob.dto.EmailCheckResponse;
import com.honjob.repository.SocialAccountRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final CertificateRepository certificateRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final SocialAccountRepository socialAccountRepository;

    public UserService(UserRepository userRepository,
                       FavoriteRepository favoriteRepository,
                       SearchHistoryRepository searchHistoryRepository,
                       CertificateRepository certificateRepository,
                       BCryptPasswordEncoder passwordEncoder,
                       SocialAccountRepository socialAccountRepository) {
        this.userRepository = userRepository;
        this.favoriteRepository = favoriteRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.certificateRepository = certificateRepository;
        this.passwordEncoder = passwordEncoder;
        this.socialAccountRepository = socialAccountRepository;
    }

    public EmailCheckResponse checkEmail(String email) {

        boolean available = !userRepository.existsByEmail(email);

        return new EmailCheckResponse(available);
    }

    public SignUpResponse signUp(SignUpRequest request) {

        if (!Boolean.TRUE.equals(request.getTermsAgreed())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "TERMS_AGREEMENT_REQUIRED",
                    "이용약관에 동의해 주세요."
            );
        }

        if (!Boolean.TRUE.equals(request.getPrivacyAgreed())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "PRIVACY_AGREEMENT_REQUIRED",
                    "개인정보 수집 및 이용에 동의해 주세요."
            );
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "DUPLICATE_EMAIL",
                    "이미 사용 중인 이메일입니다."
            );
        }

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "DUPLICATE_USERNAME",
                    "이미 사용 중인 사용자 이름입니다."
            );
        }

        User user = new User();

        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setUsername(request.getUsername());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setLocation(request.getLocation());
        user.setDesiredJob(request.getDesiredJob());
        user.setMaxCommuteTime(request.getMaxCommuteTime());

        user.setTermsAgreed(request.getTermsAgreed());
        user.setPrivacyAgreed(request.getPrivacyAgreed());
        user.setMarketingAgreed(request.isMarketingAgreed());
        user.setAgreedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        return new SignUpResponse(
                savedUser.getUserId(),
                savedUser.getEmail(),
                savedUser.getUsername()
        );
    }

    public UserInfoResponse getMyInfo(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "회원 정보를 찾을 수 없습니다."
                ));

        boolean socialMember =
                socialAccountRepository.existsByUser_UserId(userId);

        return new UserInfoResponse(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getLocation(),
                user.getDepartureAddress(),
                user.getMaxCommuteTime(),
                user.getCreatedAt(),
                socialMember
        );
    }

    @Transactional
    public UserUpdateResponse updateMyInfo(Long userId, UserUpdateRequest request) {

        if (request.getUsername() == null
                && request.getEmail() == null
                && request.getPhoneNumber() == null
                && request.getLocation() == null
                && request.getDepartureAddress() == null
                && request.getMaxCommuteTime() == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_INPUT",
                    "수정할 회원 정보를 입력해주세요."
            );
        }

        if ((request.getUsername() != null && request.getUsername().isBlank())
                || (request.getEmail() != null && request.getEmail().isBlank())
                || (request.getPhoneNumber() != null && request.getPhoneNumber().isBlank())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_INPUT",
                    "입력값은 비어 있을 수 없습니다."
            );
        }

        if (request.getPhoneNumber() != null
                && !request.getPhoneNumber().matches(
                "^(010[0-9]{8}|010-[0-9]{4}-[0-9]{4})$")) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_INPUT",
                    "올바른 휴대전화 번호를 입력해 주세요."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "회원 정보를 찾을 수 없습니다."
                ));

        if (request.getUsername() != null
                && !request.getUsername().equals(user.getUsername())) {

            if (userRepository.existsByUsername(request.getUsername())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "DUPLICATE_USERNAME",
                        "이미 사용 중인 사용자 이름입니다."
                );
            }

            user.setUsername(request.getUsername());
        }

        if (request.getEmail() != null
                && !request.getEmail().equals(user.getEmail())) {

            if (socialAccountRepository.existsByUser_UserId(userId)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "SOCIAL_EMAIL_CHANGE_NOT_ALLOWED",
                        "소셜 로그인 회원은 이메일을 변경할 수 없습니다."
                );
            }

            if (userRepository.existsByEmail(request.getEmail())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "DUPLICATE_EMAIL",
                        "이미 사용 중인 이메일입니다."
                );
            }

            user.setEmail(request.getEmail());
        }

        if (request.getPhoneNumber() != null) {
            String phoneNumber = request.getPhoneNumber()
                    .replace("-", "");

            String formattedPhoneNumber =
                    phoneNumber.substring(0, 3) + "-"
                            + phoneNumber.substring(3, 7) + "-"
                            + phoneNumber.substring(7);

            user.setPhoneNumber(formattedPhoneNumber);
        }

        if (request.getLocation() != null) {
            String location = request.getLocation().trim();

            user.setLocation(
                    location.isEmpty() ? null : location
            );
        }

        if (request.getDepartureAddress() != null) {
            String departureAddress = request.getDepartureAddress().trim();

            user.setDepartureAddress(
                    departureAddress.isEmpty() ? null : departureAddress
            );
        }

        if (request.getMaxCommuteTime() != null) {
            int maxCommuteTime = request.getMaxCommuteTime();

            if (maxCommuteTime < 0 || maxCommuteTime > 180) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_INPUT",
                        "올바른 출퇴근 희망 시간을 입력해 주세요."
                );
            }

            user.setMaxCommuteTime(
                    maxCommuteTime == 0 ? null : maxCommuteTime
            );
        }

        User savedUser = userRepository.save(user);

        return new UserUpdateResponse(
                savedUser.getUserId(),
                savedUser.getUsername(),
                savedUser.getEmail(),
                savedUser.getPhoneNumber(),
                savedUser.getLocation(),
                savedUser.getDepartureAddress(),
                savedUser.getMaxCommuteTime()
        );
    }

    @Transactional
    public UserDeleteResponse deleteMyAccount(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "USER_NOT_FOUND",
                        "회원 정보를 찾을 수 없습니다."
                ));

        favoriteRepository.deleteByUser_UserId(userId);
        searchHistoryRepository.deleteByUser_UserId(userId);
        certificateRepository.deleteByUser_UserId(userId);

        userRepository.delete(user);

        return new UserDeleteResponse(userId);
    }
}
