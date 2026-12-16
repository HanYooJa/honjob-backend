package com.honjob.service;

import com.honjob.entity.PasswordResetToken;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.PasswordResetTokenRepository;
import com.honjob.repository.UserRepository;
import com.honjob.util.PasswordResetTokenUtil;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetMailService mailService;
    private final BCryptPasswordEncoder passwordEncoder;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordResetMailService mailService,
            BCryptPasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailService = mailService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void forgotPassword(String email) {

        Optional<User> optionalUser =
                userRepository.findByEmailForUpdate(email);

        if (optionalUser.isEmpty()) {
            return;
        }

        User user = optionalUser.get();

        if (user.getPassword() == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        Optional<PasswordResetToken> existingToken =
                tokenRepository.findByUser_UserId(user.getUserId());

        if (existingToken.isPresent()
                && existingToken.get().getCreatedAt()
                .plusMinutes(1).isAfter(now)) {
            return;
        }

        String rawToken = PasswordResetTokenUtil.generateToken();

        String tokenHash =
                PasswordResetTokenUtil.hashToken(rawToken);

        PasswordResetToken resetToken =
                existingToken.orElseGet(PasswordResetToken::new);

        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setCreatedAt(now);
        resetToken.setExpiresAt(now.plusMinutes(30));

        tokenRepository.saveAndFlush(resetToken);

        mailService.sendResetEmail(user.getEmail(), rawToken);
    }

    @Transactional(readOnly = true)
    public void verifyToken(String token) {

        String tokenHash =
                PasswordResetTokenUtil.hashToken(token);

        PasswordResetToken resetToken =
                tokenRepository.findByTokenHash(tokenHash)
                        .orElseThrow(this::invalidToken);

        validateExpiration(resetToken);

        if (resetToken.getUser().getPassword() == null) {
            throw invalidToken();
        }
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {

        String tokenHash =
                PasswordResetTokenUtil.hashToken(token);

        Long userId =
                tokenRepository.findUserIdByTokenHash(tokenHash)
                        .orElseThrow(this::invalidToken);

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(this::invalidToken);

        if (user.getPassword() == null) {
            throw invalidToken();
        }

        PasswordResetToken resetToken =
                tokenRepository.findByTokenHashForUpdate(tokenHash)
                        .orElseThrow(this::invalidToken);

        validateExpiration(resetToken);

        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_INPUT",
                    "비밀번호는 72바이트를 초과할 수 없습니다."
            );
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        userRepository.save(user);

        tokenRepository.delete(resetToken);
    }

    private void validateExpiration(PasswordResetToken resetToken) {

        if (!resetToken.getExpiresAt()
                .isAfter(LocalDateTime.now())) {

            throw invalidToken();
        }
    }

    private ApiException invalidToken() {

        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_RESET_TOKEN",
                "유효하지 않거나 만료된 인증 링크입니다."
        );
    }
}