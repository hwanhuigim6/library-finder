package com.libraryfinder.api;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** 공개 배포: 하루 호출 상한 (DB 없이 가짜 카운터로). */
class DailyCapBudgetTest {

    /** api_usage 대신 쓰는 메모리 카운터 */
    static final class FakeCounter implements DailyCapBudget.Counter {
        final Map<LocalDate, Integer> calls = new HashMap<>();

        @Override
        public boolean tryUse(LocalDate day, int cap) {
            int n = calls.getOrDefault(day, 0);
            if (n >= cap) {
                return false;
            }
            calls.put(day, n + 1);
            return true;
        }
    }

    @Test
    void 상한까지만_부르고_넘으면_QUOTA() throws ApiException {
        FakeCounter counter = new FakeCounter();
        LocalDate[] day = {LocalDate.of(2026, 11, 27)};
        DailyCapBudget budget = new DailyCapBudget(counter, () -> day[0], 2);

        budget.acquire();
        budget.acquire();
        ApiException e = assertThrows(ApiException.class, budget::acquire);
        assertEquals(ApiException.Kind.QUOTA, e.getKind());
        assertTrue(e.getMessage().contains("하루 2회"), e.getMessage());
        assertEquals(2, counter.calls.get(day[0]));

        day[0] = day[0].plusDays(1);   // 다음 날이면 다시 부를 수 있다
        assertDoesNotThrow(budget::acquire);
    }

    @Test
    void DB를_못_쓰면_막지_않는다() {
        DailyCapBudget budget = new DailyCapBudget((d, cap) -> {
            throw new SQLException("연결 실패");
        }, LocalDate::now, 1);
        assertDoesNotThrow(budget::acquire);
    }

    @Test
    void 키가_없거나_상한에_닿은_것은_시도한_실패가_아니다() {
        assertFalse(ApiException.Kind.NOT_CONFIGURED.attempted());
        assertFalse(ApiException.Kind.QUOTA.attempted());
        assertTrue(ApiException.Kind.HTTP.attempted());
        assertTrue(ApiException.Kind.NETWORK.attempted());
    }
}
