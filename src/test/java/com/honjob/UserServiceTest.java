package com.honjob;

import com.honjob.dto.UserInfoResponse;
import com.honjob.dto.UserUpdateRequest;
import com.honjob.dto.UserUpdateResponse;
import com.honjob.entity.User;
import com.honjob.exception.ApiException;
import com.honjob.repository.CertificateRepository;
import com.honjob.repository.FavoriteRepository;
import com.honjob.repository.SearchHistoryRepository;
import com.honjob.repository.SocialAccountRepository;
import com.honjob.repository.UserRepository;
import com.honjob.service.UserService;
import com.honjob.dto.UserDeleteResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.InOrder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private SearchHistoryRepository searchHistoryRepository;

    @Mock
    private CertificateRepository certificateRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private SocialAccountRepository socialAccountRepository;

    @InjectMocks
    private UserService userService;

    private final Long userId = 1L;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(userId);
        user.setUsername("테스트회원");
        user.setEmail("test@example.com");
        user.setPhoneNumber(null);
    }

    @Test
    void getMyInfoForRegularUser() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(socialAccountRepository.existsByUser_UserId(userId))
                .thenReturn(false);

        UserInfoResponse response = userService.getMyInfo(userId);

        assertEquals(userId, response.getUserId());
        assertEquals(user.getEmail(), response.getEmail());
        assertFalse(response.isSocialMember());
    }

    @Test
    void getMyInfoForSocialUser() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(socialAccountRepository.existsByUser_UserId(userId))
                .thenReturn(true);

        UserInfoResponse response = userService.getMyInfo(userId);

        assertTrue(response.isSocialMember());
    }

    @Test
    void updateUsernameWithoutPhoneNumber() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setUsername("변경된회원");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByUsername("변경된회원"))
                .thenReturn(false);

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("변경된회원", response.getUsername());
        assertNull(response.getPhoneNumber());

        verify(userRepository).save(user);
    }

    @Test
    void updateEmailForSocialUserThrowsException() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setEmail("changed@example.com");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(socialAccountRepository.existsByUser_UserId(userId))
                .thenReturn(true);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateMyInfo(userId, request)
        );

        assertEquals(
                "SOCIAL_EMAIL_CHANGE_NOT_ALLOWED",
                exception.getErrorCode()
        );

        assertEquals("test@example.com", user.getEmail());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateEmailForRegularUserSuccessfully() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setEmail("changed@example.com");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(socialAccountRepository.existsByUser_UserId(userId))
                .thenReturn(false);

        when(userRepository.existsByEmail("changed@example.com"))
                .thenReturn(false);

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("changed@example.com", response.getEmail());

        verify(userRepository).save(user);
    }

    @Test
    void updatePhoneNumberWithoutHyphens() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setPhoneNumber("01012345678");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("010-1234-5678", response.getPhoneNumber());

        verify(userRepository).save(user);
    }

    @Test
    void updatePhoneNumberWithHyphens() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setPhoneNumber("010-1234-5678");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("010-1234-5678", response.getPhoneNumber());

        verify(userRepository).save(user);
    }

    @Test
    void updateInvalidPhoneNumberThrowsException() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setPhoneNumber("010-1234-567");

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateMyInfo(userId, request)
        );

        assertEquals("INVALID_INPUT", exception.getErrorCode());

        verifyNoInteractions(userRepository);
    }

    @Test
    void updatePhoneNumberWithLettersThrowsException() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setPhoneNumber("abcdefghijk");

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateMyInfo(userId, request)
        );

        assertEquals("INVALID_INPUT", exception.getErrorCode());

        verifyNoInteractions(userRepository);
    }

    @Test
    void getMyInfoIncludesLocationAndDepartureAddress() {
        user.setLocation("경기도 고양시");
        user.setDepartureAddress("경기도 고양시 덕양구 소원로 102");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        UserInfoResponse response =
                userService.getMyInfo(userId);

        assertEquals(
                "경기도 고양시",
                response.getLocation()
        );

        assertEquals(
                "경기도 고양시 덕양구 소원로 102",
                response.getDepartureAddress()
        );
    }

    @Test
    void updateLocationAndDepartureAddressSuccessfully() {
        UserUpdateRequest request = new UserUpdateRequest();

        request.setLocation("  경기도 고양시  ");
        request.setDepartureAddress("  경기도 고양시 덕양구 소원로 102  ");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("경기도 고양시", response.getLocation());

        assertEquals(
                "경기도 고양시 덕양구 소원로 102",
                response.getDepartureAddress()
        );

        assertEquals(response.getLocation(), user.getLocation());
        assertEquals(response.getDepartureAddress(), user.getDepartureAddress());

        verify(userRepository).save(user);
    }

    @Test
    void clearLocationAndDepartureAddress() {
        user.setLocation("경기도 고양시");
        user.setDepartureAddress("경기도 고양시 덕양구 소원로 102");

        UserUpdateRequest request = new UserUpdateRequest();

        request.setLocation("");
        request.setDepartureAddress("   ");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertNull(response.getLocation());
        assertNull(response.getDepartureAddress());

        assertNull(user.getLocation());
        assertNull(user.getDepartureAddress());

        verify(userRepository).save(user);
    }

    @Test
    void preserveLocationAndDepartureAddressWhenNotProvided() {
        user.setLocation("경기도 고양시");
        user.setDepartureAddress("경기도 고양시 덕양구 소원로 102");

        UserUpdateRequest request = new UserUpdateRequest();
        request.setUsername("변경된회원");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByUsername("변경된회원"))
                .thenReturn(false);

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("변경된회원", response.getUsername());
        assertEquals("경기도 고양시", response.getLocation());

        assertEquals(
                "경기도 고양시 덕양구 소원로 102",
                response.getDepartureAddress()
        );

        verify(userRepository).save(user);
    }

    @Test
    void updateMaxCommuteTimeSuccessfully() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setMaxCommuteTime(60);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals(60, response.getMaxCommuteTime());
        assertEquals(60, user.getMaxCommuteTime());

        verify(userRepository).save(user);
    }

    @Test
    void changeMaxCommuteTimeSuccessfully() {
        user.setMaxCommuteTime(60);

        UserUpdateRequest request = new UserUpdateRequest();
        request.setMaxCommuteTime(90);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals(90, response.getMaxCommuteTime());
        assertEquals(90, user.getMaxCommuteTime());

        verify(userRepository).save(user);
    }

    @Test
    void clearMaxCommuteTime() {
        user.setMaxCommuteTime(60);

        UserUpdateRequest request = new UserUpdateRequest();
        request.setMaxCommuteTime(0);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertNull(response.getMaxCommuteTime());
        assertNull(user.getMaxCommuteTime());

        verify(userRepository).save(user);
    }

    @Test
    void updateNegativeMaxCommuteTimeThrowsException() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setMaxCommuteTime(-1);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateMyInfo(userId, request)
        );

        assertEquals("INVALID_INPUT", exception.getErrorCode());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void updateExcessiveMaxCommuteTimeThrowsException() {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setMaxCommuteTime(181);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.updateMyInfo(userId, request)
        );

        assertEquals("INVALID_INPUT", exception.getErrorCode());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void preserveMaxCommuteTimeWhenNotProvided() {
        user.setMaxCommuteTime(60);

        UserUpdateRequest request = new UserUpdateRequest();
        request.setUsername("변경된회원");

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByUsername("변경된회원"))
                .thenReturn(false);

        when(userRepository.save(user))
                .thenReturn(user);

        UserUpdateResponse response =
                userService.updateMyInfo(userId, request);

        assertEquals("변경된회원", response.getUsername());
        assertEquals(60, response.getMaxCommuteTime());
        assertEquals(60, user.getMaxCommuteTime());

        verify(userRepository).save(user);
    }

    @Test
    void getMyInfoIncludesMaxCommuteTime() {
        user.setMaxCommuteTime(60);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        UserInfoResponse response =
                userService.getMyInfo(userId);

        assertEquals(60, response.getMaxCommuteTime());
    }

    @Test
    void deleteMyAccountSuccessfully() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        UserDeleteResponse response =
                userService.deleteMyAccount(userId);

        assertEquals(userId, response.getUserId());

        InOrder inOrder = inOrder(
                favoriteRepository,
                searchHistoryRepository,
                certificateRepository,
                userRepository
        );

        inOrder.verify(favoriteRepository)
                .deleteByUser_UserId(userId);

        inOrder.verify(searchHistoryRepository)
                .deleteByUser_UserId(userId);

        inOrder.verify(certificateRepository)
                .deleteByUser_UserId(userId);

        inOrder.verify(userRepository).delete(user);
    }

    @Test
    void deleteMyAccountWhenUserNotFound() {
        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        ApiException exception = assertThrows(
                ApiException.class,
                () -> userService.deleteMyAccount(userId)
        );

        assertEquals("USER_NOT_FOUND", exception.getErrorCode());

        verifyNoInteractions(
                favoriteRepository,
                searchHistoryRepository,
                certificateRepository
        );

        verify(userRepository, never()).delete(any(User.class));
    }
}