package com.honjob;

import com.honjob.entity.PasswordResetToken;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.PasswordResetTokenRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.PasswordResetMailService;
import com.honjob.service.PasswordResetService;
import com.honjob.util.PasswordResetTokenUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository tokenRepository;

    @Mock
    private PasswordResetMailService mailService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private PasswordResetService passwordResetService;

    private final Long userId = 1L;
    private final String email = "test@example.com";
    private final String rawToken = "test-reset-token";
    private final String newPassword = "NewTest1234!";

    private String tokenHash;
    private User user;
    private PasswordResetToken resetToken;

    @BeforeEach
    void setUp() {
        tokenHash = PasswordResetTokenUtil.hashToken(rawToken);

        user = new User();
        user.setUserId(userId);
        user.setEmail(email);
        user.setPassword("old-encoded-password");

        resetToken = new PasswordResetToken();
        resetToken.setTokenId(1L);
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setCreatedAt(LocalDateTime.now().minusMinutes(2));
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(28));
    }

    @Test
    void forgotPasswordWithUnknownEmailDoesNotSendMail() {
        when(userRepository.findByEmailForUpdate(email))
                .thenReturn(Optional.empty());

        passwordResetService.forgotPassword(email);

        verifyNoInteractions(tokenRepository, mailService);
    }

    @Test
    void forgotPasswordCreatesTokenAndSendsMail() {
        when(userRepository.findByEmailForUpdate(email))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByUser_UserId(userId))
                .thenReturn(Optional.empty());

        passwordResetService.forgotPassword(email);

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);

        ArgumentCaptor<String> rawTokenCaptor =
                ArgumentCaptor.forClass(String.class);

        InOrder inOrder = inOrder(tokenRepository, mailService);

        inOrder.verify(tokenRepository)
                .saveAndFlush(tokenCaptor.capture());

        inOrder.verify(mailService)
                .sendResetEmail(eq(email), rawTokenCaptor.capture());

        PasswordResetToken savedToken = tokenCaptor.getValue();
        String generatedToken = rawTokenCaptor.getValue();

        assertEquals(user, savedToken.getUser());

        assertEquals(
                PasswordResetTokenUtil.hashToken(generatedToken),
                savedToken.getTokenHash()
        );

        assertNotEquals(generatedToken, savedToken.getTokenHash());

        assertEquals(
                savedToken.getCreatedAt().plusMinutes(30),
                savedToken.getExpiresAt()
        );
    }

    @Test
    void forgotPasswordWithinOneMinuteDoesNotReissueToken() {
        resetToken.setCreatedAt(LocalDateTime.now().minusSeconds(10));

        when(userRepository.findByEmailForUpdate(email))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resetToken));

        passwordResetService.forgotPassword(email);

        assertEquals(tokenHash, resetToken.getTokenHash());

        verify(tokenRepository, never())
                .saveAndFlush(any(PasswordResetToken.class));

        verifyNoInteractions(mailService);
    }

    @Test
    void forgotPasswordReissuesExistingToken() {
        when(userRepository.findByEmailForUpdate(email))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByUser_UserId(userId))
                .thenReturn(Optional.of(resetToken));

        String oldTokenHash = resetToken.getTokenHash();

        passwordResetService.forgotPassword(email);

        ArgumentCaptor<String> rawTokenCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(tokenRepository).saveAndFlush(resetToken);

        verify(mailService)
                .sendResetEmail(eq(email), rawTokenCaptor.capture());

        assertNotEquals(oldTokenHash, resetToken.getTokenHash());

        assertEquals(
                PasswordResetTokenUtil.hashToken(rawTokenCaptor.getValue()),
                resetToken.getTokenHash()
        );

        assertEquals(
                resetToken.getCreatedAt().plusMinutes(30),
                resetToken.getExpiresAt()
        );
    }

    @Test
    void verifyValidTokenSuccessfully() {
        when(tokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(resetToken));

        assertDoesNotThrow(
                () -> passwordResetService.verifyToken(rawToken)
        );
    }

    @Test
    void verifyExpiredTokenThrowsException() {
        resetToken.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(tokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(resetToken));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.verifyToken(rawToken)
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());
    }

    @Test
    void verifyUnknownTokenThrowsException() {
        when(tokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.verifyToken(rawToken)
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());
    }

    @Test
    void resetPasswordSuccessfully() {
        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        when(passwordEncoder.encode(newPassword))
                .thenReturn("new-encoded-password");

        passwordResetService.resetPassword(rawToken, newPassword);

        assertEquals("new-encoded-password", user.getPassword());

        InOrder inOrder = inOrder(
                tokenRepository,
                userRepository,
                passwordEncoder
        );

        inOrder.verify(tokenRepository)
                .findUserIdByTokenHash(tokenHash);

        inOrder.verify(userRepository)
                .findByIdForUpdate(userId);

        inOrder.verify(tokenRepository)
                .findByTokenHashForUpdate(tokenHash);

        inOrder.verify(passwordEncoder).encode(newPassword);
        inOrder.verify(userRepository).save(user);
        inOrder.verify(tokenRepository).delete(resetToken);
    }

    @Test
    void resetPasswordWithExpiredTokenThrowsException() {
        resetToken.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken, newPassword
                )
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());

        verifyPasswordNotChanged();
    }

    @Test
    void resetPasswordWithUnknownTokenThrowsException() {
        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken, newPassword
                )
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());

        verifyNoInteractions(userRepository);
        verifyPasswordNotChanged();
    }

    @Test
    void resetPasswordWithMissingUserThrowsException() {
        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken, newPassword
                )
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());

        verifyPasswordNotChanged();
    }

    @Test
    void resetPasswordWithTokenDeletedAfterLockThrowsException() {
        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken, newPassword
                )
        );

        assertEquals("INVALID_RESET_TOKEN", exception.getErrorCode());

        verifyPasswordNotChanged();
    }

    @Test
    void resetPasswordExceeding72BytesThrowsException() {
        String longPassword = "Ab1!" + "가".repeat(23);

        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));

        when(tokenRepository.findByTokenHashForUpdate(tokenHash))
                .thenReturn(Optional.of(resetToken));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken, longPassword
                )
        );

        assertEquals("INVALID_INPUT", exception.getErrorCode());

        verifyPasswordNotChanged();
    }

    @Test
    void forgotPasswordForSocialUserDoesNotSendMail() {
        user.setPassword(null);

        when(userRepository.findByEmailForUpdate(email))
                .thenReturn(Optional.of(user));

        passwordResetService.forgotPassword(email);

        verifyNoInteractions(tokenRepository, mailService);

        assertNull(user.getPassword());
    }

    @Test
    void verifyTokenForSocialUserThrowsException() {
        user.setPassword(null);

        when(tokenRepository.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(resetToken));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.verifyToken(rawToken)
        );

        assertEquals(
                "INVALID_RESET_TOKEN",
                exception.getErrorCode()
        );

        assertNull(user.getPassword());
    }

    @Test
    void resetPasswordForSocialUserThrowsException() {
        user.setPassword(null);

        when(tokenRepository.findUserIdByTokenHash(tokenHash))
                .thenReturn(Optional.of(userId));

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> passwordResetService.resetPassword(
                        rawToken,
                        newPassword
                )
        );

        assertEquals(
                "INVALID_RESET_TOKEN",
                exception.getErrorCode()
        );

        assertNull(user.getPassword());

        verifyNoInteractions(passwordEncoder);

        verify(userRepository, never())
                .save(any(User.class));

        verify(tokenRepository, never())
                .delete(any(PasswordResetToken.class));
    }

    private void verifyPasswordNotChanged() {
        assertEquals("old-encoded-password", user.getPassword());

        verifyNoInteractions(passwordEncoder);

        verify(userRepository, never())
                .save(any(User.class));

        verify(tokenRepository, never())
                .delete(any(PasswordResetToken.class));
    }
}