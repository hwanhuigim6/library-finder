package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.libraryfinder.dao.FetchRecord;

/** 수집 상태 4가지 판정 (PLAN.md 8장). */
class FetchStatusTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 11, 22, 10, 0);

    private static FetchRecord record(LocalDateTime succeededAt, Integer numFound, String lastError) {
        return new FetchRecord(1L, "9788936434120", "11", "", succeededAt, numFound, T, lastError);
    }

    @Test
    void 기록이_없으면_미수집() {
        assertEquals(FetchStatus.NOT_COLLECTED, FetchStatus.of(null));
    }

    @Test
    void 성공했으면_0곳이어도_정상() {
        FetchStatus s = FetchStatus.of(record(T, 0, null));
        assertEquals(FetchStatus.OK, s);
        assertTrue(s.hasUsableData(), "0곳은 확인된 사실이므로 집계에 쓴다");
    }

    @Test
    void 예전_성공_뒤_실패면_예전_데이터() {
        FetchStatus s = FetchStatus.of(record(T, 12, "네트워크 오류: 응답 시간 초과"));
        assertEquals(FetchStatus.STALE, s);
        assertTrue(s.hasUsableData());
    }

    @Test
    void 한_번도_성공_못_했으면_확인_불가() {
        FetchStatus s = FetchStatus.of(record(null, null, "HTTP 오류: HTTP 500"));
        assertEquals(FetchStatus.UNKNOWN, s);
        assertFalse(s.hasUsableData(), "모르는 책을 '미소장'으로 세면 안 된다");
    }
}
