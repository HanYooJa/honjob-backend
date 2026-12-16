package com.honjob;

import com.honjob.exception.ApiException;
import com.honjob.service.NaverStateService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NaverStateServiceTest {

    private NaverStateService naverStateService;

    @BeforeEach
    void setUp() {
        naverStateService = new NaverStateService();
    }

    @Test
    void createState_success() {
        NaverStateService.StateResponse response =
                naverStateService.createState();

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
        NaverStateService.StateResponse first =
                naverStateService.createState();

        NaverStateService.StateResponse second =
                naverStateService.createState();

        assertNotEquals(first.state(), second.state());
        assertNotEquals(first.browserToken(), second.browserToken());
    }

    @Test
    void validateAndConsume_success() {
        NaverStateService.StateResponse response =
                naverStateService.createState();

        assertDoesNotThrow(() ->
                naverStateService.validateAndConsume(
                        response.state(),
                        response.browserToken()
                )
        );
    }

    @Test
    void validateAndConsume_reusedState() {
        NaverStateService.StateResponse response =
                naverStateService.createState();

        naverStateService.validateAndConsume(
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
        NaverStateService.StateResponse response =
                naverStateService.createState();

        assertInvalidState(
                response.state(),
                "invalid-browser-token"
        );

        assertDoesNotThrow(() ->
                naverStateService.validateAndConsume(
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
        NaverStateService.StateResponse response =
                naverStateService.createState();

        expireState(response);

        assertInvalidState(
                response.state(),
                response.browserToken()
        );

        assertFalse(getStates().containsKey(response.state()));
    }

    @Test
    void createState_removesExpiredStates() throws Exception {
        NaverStateService.StateResponse response =
                naverStateService.createState();

        expireState(response);

        NaverStateService.StateResponse newResponse =
                naverStateService.createState();

        assertFalse(getStates().containsKey(response.state()));
        assertTrue(getStates().containsKey(newResponse.state()));
    }

    @Test
    void createState_exceedsMaximumPendingStates() {
        for (int i = 0; i < 1000; i++) {
            naverStateService.createState();
        }

        ApiException exception = assertThrows(
                ApiException.class,
                () -> naverStateService.createState()
        );

        assertEquals(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getStatus()
        );

        assertEquals(
                "TOO_MANY_NAVER_REQUESTS",
                exception.getErrorCode()
        );
    }

    private void assertInvalidState(
            String state,
            String browserToken
    ) {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> naverStateService.validateAndConsume(
                        state,
                        browserToken
                )
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("INVALID_NAVER_STATE", exception.getErrorCode());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getStates() throws Exception {
        Field field =
                NaverStateService.class.getDeclaredField("states");

        field.setAccessible(true);

        return (Map<String, Object>) field.get(naverStateService);
    }

    private void expireState(
            NaverStateService.StateResponse response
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