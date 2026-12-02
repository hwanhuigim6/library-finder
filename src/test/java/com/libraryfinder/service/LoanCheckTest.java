package com.libraryfinder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.libraryfinder.api.dto.BookInfo;
import com.libraryfinder.api.dto.LibraryInfo;
import com.libraryfinder.dao.CompareDao.FetchRow;
import com.libraryfinder.dao.CompareDao.LibraryCount;
import com.libraryfinder.dao.FetchRecord;
import com.libraryfinder.dao.LoanCheck;

/** 5단계 규칙: 상태 판정, "오늘 조회했으면 다시 부르지 않음", 펼친 도서관만 대출 상태를 붙임. */
class LoanCheckTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 22);
    private static final LocalDateTime NOW = TODAY.atTime(14, 3);

    private static LoanCheck ok(String has, String loan, LocalDateTime at) {
        return new LoanCheck("L1", "A", has, loan, at.toLocalDate().minusDays(1), at, at, null);
    }

    @Test
    void 상태_판정() {
        assertEquals(LoanStatus.NOT_CHECKED, LoanStatus.of(null));
        assertEquals(LoanStatus.AVAILABLE, LoanStatus.of(ok("Y", "Y", NOW)));
        assertEquals(LoanStatus.ON_LOAN, LoanStatus.of(ok("Y", "N", NOW)));
        assertEquals(LoanStatus.MISMATCH, LoanStatus.of(ok("N", "N", NOW)));
        assertEquals(LoanStatus.FAILED, LoanStatus.of(new LoanCheck("L1", "A", null, null, null, null, NOW, "HTTP 500")));
        // 예전 성공 + 최신 실패 → 예전 값으로 판정 (화면에 "최신 조회 실패" 따로 표시)
        assertEquals(LoanStatus.AVAILABLE,
                LoanStatus.of(new LoanCheck("L1", "A", "Y", "Y", TODAY.minusDays(3), NOW.minusDays(2), NOW, "타임아웃")));
    }

    @Test
    void 오늘_성공한_조회가_있으면_부르지_않는다() {
        assertTrue(LoanCheckService.needsCheck(null, TODAY));
        assertFalse(LoanCheckService.needsCheck(ok("Y", "N", NOW), TODAY));
        assertFalse(LoanCheckService.needsCheck(ok("Y", "N", TODAY.atTime(0, 1)), TODAY));
        assertTrue(LoanCheckService.needsCheck(ok("Y", "N", NOW.minusDays(1)), TODAY), "어제 조회 → 다시");
        assertTrue(LoanCheckService.needsCheck(new LoanCheck("L1", "A", "Y", "Y", TODAY.minusDays(1), NOW, NOW, "HTTP 500"),
                TODAY), "오늘 마지막 시도가 실패 → 다시");
        assertTrue(LoanCheckService.needsCheck(new LoanCheck("L1", "A", null, null, null, null, NOW, "x"), TODAY));
    }

    @Test
    void 기준일은_조회일_전날() {
        assertEquals("2026-11-21", ok("Y", "Y", NOW).basisDateText());
        assertEquals("2026-11-22 14:03", ok("Y", "Y", NOW).checkedAtText());
        // 화면 배지: 오늘 조회한 것은 "어제", 며칠 지난 조회 결과는 기준 날짜(월-일)
        assertEquals("어제", ok("Y", "Y", NOW).basisDayWord(TODAY));
        assertEquals("11-21", ok("Y", "Y", NOW).basisDayWord(TODAY.plusDays(2)));
        assertEquals("", new LoanCheck("L1", "A", null, null, null, null, NOW, "x").basisDayWord(TODAY));
    }

    @Test
    void 펼친_도서관에만_소장_책의_대출_상태를_붙인다() {
        BookInfo a = new BookInfo("A", "책A", "", "", "", "", "");
        BookInfo b = new BookInfo("B", "책B", "", "", "", "", "");
        LocalDateTime t = LocalDateTime.of(2026, 11, 22, 10, 15);
        Map<String, FetchRow> fetches = Map.of(
                "A", new FetchRow(new FetchRecord(1, "A", "11", "", t, 2, t, null), 2),
                "B", new FetchRow(new FetchRecord(2, "B", "11", "", t, 1, t, null), 1));
        List<LibraryCount> counts = List.of(
                new LibraryCount(new LibraryInfo("L1", "가", "", "", "", "", "", "", ""), 2),
                new LibraryCount(new LibraryInfo("L2", "나", "", "", "", "", "", "", ""), 1));
        Map<String, Set<String>> held = Map.of("L1", Set.of("A", "B"), "L2", Set.of("A"));
        Map<String, LoanCheck> loans = Map.of("A", ok("Y", "Y", NOW));   // B는 아직 조회 안 함

        CompareView v = CompareView.assemble(List.of("A", "B"), Map.of("A", a, "B", b), fetches, counts, held, 1,
                "L1", loans);
        CompareView.LibraryRow l1 = v.libraries().get(0);
        assertTrue(l1.open());
        assertEquals(List.of(LoanStatus.AVAILABLE, LoanStatus.NOT_CHECKED),
                l1.loans().stream().map(CompareView.LoanRow::status).toList());
        assertEquals("2026-11-22 10:15", l1.loans().get(0).collectedAtText());
        assertNull(l1.loans().get(1).check());
        assertFalse(v.libraries().get(1).open());
        assertTrue(v.libraries().get(1).loans().isEmpty());

        CompareView none = CompareView.assemble(List.of("A", "B"), Map.of("A", a, "B", b), fetches, counts, held, 1,
                "L9", loans);
        assertTrue(none.libraries().stream().noneMatch(CompareView.LibraryRow::open), "목록에 없는 코드는 펼치지 않음");
    }
}
