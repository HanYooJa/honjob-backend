package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.KakaoStateService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class KakaoStateServiceTest {

    private KakaoStateService kakaoStateService;

    @BeforeEach
    void setUp() {
        kakaoStateService = new KakaoStateService();
    }

    @Test
    void createState_success() {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        assertNotNull(response.state());
        assertNotNull(response.browserToken());

        assertFalse(response.state().isBlank());
        assertFalse(response.browserToken().isBlank());

        assertEquals(43, response.state().length());
        assertEquals(43, response.browserToken().length());

        assertTrue(response.state().matches("[A-Za-z0-9_-]+"));
        assertTrue(response.browserToken().matches("[A-Za-z0-9_-]+"));

        assertNotEquals(response.state(), response.browserToken());
    }

    @Test
    void createState_generatesDifferentTokens() {
        KakaoStateService.StateResponse first =
                kakaoStateService.createState();

        KakaoStateService.StateResponse second =
                kakaoStateService.createState();

        assertNotEquals(first.state(), second.state());
        assertNotEquals(first.browserToken(), second.browserToken());
    }

    @Test
    void validateAndConsume_success() {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        assertDoesNotThrow(() ->
                kakaoStateService.validateAndConsume(
                        response.state(),
                        response.browserToken()
                )
        );
    }

    @Test
    void validateAndConsume_reusedState() {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        kakaoStateService.validateAndConsume(
                response.state(),
                response.browserToken()
        );

        assertInvalidState(
                response.state(),
                response.browserToken()
        );
    }

    @Test
    void validateAndConsume_unknownState() {
        assertInvalidState(
                "invalid-state",
                "invalid-browser-token"
        );
    }

    @Test
    void validateAndConsume_wrongBrowserToken() {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        assertInvalidState(
                response.state(),
                "invalid-browser-token"
        );

        assertDoesNotThrow(() ->
                kakaoStateService.validateAndConsume(
                        response.state(),
                        response.browserToken()
                )
        );
    }

    @Test
    void validateAndConsume_nullValues() {
        assertInvalidState(null, "browser-token");
        assertInvalidState("state", null);
    }

    @Test
    void validateAndConsume_blankValues() {
        assertInvalidState(" ", "browser-token");
        assertInvalidState("state", " ");
    }

    @Test
    void validateAndConsume_expiredState() throws Exception {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        expireState(response);

        assertInvalidState(
                response.state(),
                response.browserToken()
        );

        assertFalse(getStates().containsKey(response.state()));
    }

    @Test
    void createState_removesExpiredStates() throws Exception {
        KakaoStateService.StateResponse response =
                kakaoStateService.createState();

        expireState(response);

        KakaoStateService.StateResponse newResponse =
                kakaoStateService.createState();

        assertFalse(getStates().containsKey(response.state()));
        assertTrue(getStates().containsKey(newResponse.state()));
    }

    @Test
    void createState_exceedsMaximumPendingStates() {
        for (int i = 0; i < 1000; i++) {
            kakaoStateService.createState();
        }

        ApiException exception = assertThrows(
                ApiException.class,
                () -> kakaoStateService.createState()
        );

        assertEquals(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getStatus()
        );

        assertEquals(
                "TOO_MANY_KAKAO_REQUESTS",
                exception.getErrorCode()
        );
    }

    private void assertInvalidState(
            String state,
            String browserToken
    ) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> kakaoStateService.validateAndConsume(
                        state,
                        browserToken
                )
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("INVALID_KAKAO_STATE", exception.getErrorCode());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getStates() throws Exception {
        Field field =
                KakaoStateService.class.getDeclaredField("states");

        field.setAccessible(true);

        return (Map<String, Object>) field.get(kakaoStateService);
    }

    private void expireState(
            KakaoStateService.StateResponse response
    ) throws Exception {

        Map<String, Object> states = getStates();

        Object stateInfo = states.get(response.state());

        Constructor<?> constructor =
                stateInfo.getClass().getDeclaredConstructor(
                        String.class,
                        Instant.class
                );

        constructor.setAccessible(true);

        Object expiredState = constructor.newInstance(
                response.browserToken(),
                Instant.now().minusSeconds(1)
        );

        states.put(response.state(), expiredState);
    }
}