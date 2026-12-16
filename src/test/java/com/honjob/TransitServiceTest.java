package com.honjob;

import com.honjob.service.TransitService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@EnabledIfSystemProperty(
        named = "external.api.test",
        matches = "true"
)
class TransitServiceTest {
    @Autowired
    private TransitService transitService;

    @Test
    void transitTimeTest() {

        Integer transitTime = transitService.getTransitTime(
                127.105216,
                37.3595033,
                127.027621,
                37.497942
        );

        System.out.println("transitTime = " + transitTime);
    }
}
