package com.libraryfinder.util;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** 모든 시각은 한국 시간(Asia/Seoul)으로 저장하고 보여 준다. */
public final class Times {

    public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private static final DateTimeFormatter TEXT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Times() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(SEOUL).truncatedTo(ChronoUnit.SECONDS);
    }

    public static String text(LocalDateTime time) {
        return time == null ? "" : TEXT.format(time);
    }
}
