package com.libraryfinder.dao;

import java.time.LocalDateTime;

import com.libraryfinder.util.Times;

/** holding_fetch 한 행: "이 책을 이 지역 범위로 조회한 결과". */
public record FetchRecord(
        long fetchId,
        String isbn13,
        String region,
        String dtlRegion,
        LocalDateTime succeededAt,
        Integer numFound,
        LocalDateTime lastAttemptAt,
        String lastError) {

    public String succeededAtText() {
        return Times.text(succeededAt);
    }

    public String lastAttemptAtText() {
        return Times.text(lastAttemptAt);
    }
}
