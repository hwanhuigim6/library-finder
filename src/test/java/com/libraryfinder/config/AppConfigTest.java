package com.libraryfinder.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AppConfigTest {

    @Test
    void 하루_상한_값_읽기() {
        assertEquals(300, AppConfig.parseCap("300"));
        assertEquals(300, AppConfig.parseCap(" 300 "));
        assertEquals(AppConfig.DEFAULT_DAILY_CAP, AppConfig.parseCap(null));
        assertEquals(AppConfig.DEFAULT_DAILY_CAP, AppConfig.parseCap("0"));
        assertEquals(AppConfig.DEFAULT_DAILY_CAP, AppConfig.parseCap("-5"));
        assertEquals(AppConfig.DEFAULT_DAILY_CAP, AppConfig.parseCap("많이"));
    }
}
